package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.model.ConnectionType
import com.example.model.IslandEvent
import com.example.model.IslandMode
import com.example.model.IslandSettings
import com.example.model.IslandState
import com.example.model.RingerMode
import com.example.service.DynamicIslandOverlayService
import com.example.ui.components.DynamicIslandHost
import com.example.ui.theme.AppleBlue
import com.example.ui.theme.AppleGreen
import com.example.ui.theme.AppleOrange
import com.example.ui.theme.ApplePink
import com.example.ui.theme.ApplePurple
import com.example.ui.theme.AppleRed
import com.example.ui.theme.AppleTeal
import com.example.ui.theme.AppleYellow
import com.example.ui.theme.IslandCard
import com.example.ui.theme.IslandCardBorder
import com.example.ui.theme.IslandTextPrimary
import com.example.ui.theme.IslandTextSecondary

@Composable
fun DashboardScreen(
    state: IslandState,
    settings: IslandSettings,
    onSettingsChanged: (IslandSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val stateManager = IslandStateManager.getInstance(context)
    val hasOverlayPermission = Settings.canDrawOverlays(context)
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- 1. Dynamic Island Interactive Live Stage ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("island_preview_card"),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0B0E)),
            shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, IslandCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp, horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LIVE ISLAND PREVIEW",
                        color = IslandTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )

                    Text(
                        text = "Tap to Expand / Swipe Up",
                        color = AppleTeal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // The Living Island!
                DynamicIslandHost(
                    state = state,
                    settings = settings,
                    onExpand = { stateManager.expandIsland() },
                    onCollapse = { stateManager.collapseIsland() },
                    onDismiss = { stateManager.dismissCurrentOrEvent() }
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = when (state.mode) {
                        IslandMode.IDLE -> "State: Idle (Pill over camera)"
                        IslandMode.MINI -> "State: Mini Active Indicator"
                        IslandMode.SPLIT -> "State: Dual Split Island"
                        IslandMode.EXPANDED -> "State: Full Expanded Controls"
                    },
                    color = IslandTextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- 2. System Floating Overlay Master Switch ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("overlay_toggle_card"),
            colors = CardDefaults.cardColors(containerColor = IslandCard),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, IslandCardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (settings.isOverlayEnabled) AppleGreen.copy(alpha = 0.2f) else Color(0xFF2C2C2E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = if (settings.isOverlayEnabled) AppleGreen else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Floating System Overlay",
                            color = IslandTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (!hasOverlayPermission) {
                                "Tap to grant Overlay Permission"
                            } else if (settings.isOverlayEnabled) {
                                "Running over other apps"
                            } else {
                                "Turn on to show on screen"
                            },
                            color = if (!hasOverlayPermission) AppleOrange else IslandTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Switch(
                    checked = settings.isOverlayEnabled && hasOverlayPermission,
                    onCheckedChange = { enabled ->
                        if (enabled && !hasOverlayPermission) {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } else {
                            val updated = settings.copy(isOverlayEnabled = enabled)
                            onSettingsChanged(updated)
                            if (enabled) {
                                DynamicIslandOverlayService.start(context)
                            } else {
                                DynamicIslandOverlayService.stop(context)
                            }
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AppleGreen
                    ),
                    modifier = Modifier.testTag("overlay_switch")
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- 3. Event Simulator / Test Pad ---
        Text(
            text = "EVENT SIMULATOR & TEST SUITE",
            color = IslandTextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Grid of interactive test buttons
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Music & Charging
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SimulatorCard(
                    title = "Music Player",
                    subtitle = "Now Playing",
                    icon = Icons.Default.MusicNote,
                    accentColor = ApplePink,
                    modifier = Modifier.weight(1f),
                    testTag = "test_music_btn",
                    onClick = {
                        stateManager.postEvent(
                            IslandEvent.Music(
                                id = "music",
                                title = "Starboy",
                                artist = "The Weeknd ft. Daft Punk",
                                isPlaying = true,
                                progressMs = 45000L,
                                durationMs = 230000L
                            ),
                            autoExpand = true
                        )
                    }
                )

                SimulatorCard(
                    title = "Charging",
                    subtitle = "85% Fast Charge",
                    icon = Icons.Default.Bolt,
                    accentColor = AppleGreen,
                    modifier = Modifier.weight(1f),
                    testTag = "test_charging_btn",
                    onClick = {
                        stateManager.postEvent(
                            IslandEvent.Charging(
                                batteryPct = 85,
                                isCharging = true,
                                chargeType = "MagSafe Fast Charging",
                                isFull = false
                            ),
                            autoExpand = true,
                            temporaryDurationMs = 4500L
                        )
                    }
                )
            }

            // Row 2: Incoming Call & 1-Min Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SimulatorCard(
                    title = "Incoming Call",
                    subtitle = "John Appleseed",
                    icon = Icons.Default.Phone,
                    accentColor = AppleBlue,
                    modifier = Modifier.weight(1f),
                    testTag = "test_call_btn",
                    onClick = {
                        stateManager.postEvent(
                            IslandEvent.IncomingCall(
                                callerName = "John Appleseed",
                                callerNumber = "+1 (555) 019-2834"
                            ),
                            autoExpand = true
                        )
                    }
                )

                SimulatorCard(
                    title = "Timer",
                    subtitle = "60s Countdown",
                    icon = Icons.Default.Timer,
                    accentColor = AppleOrange,
                    modifier = Modifier.weight(1f),
                    testTag = "test_timer_btn",
                    onClick = {
                        stateManager.postEvent(
                            IslandEvent.Timer(
                                remainingSeconds = 60,
                                totalSeconds = 60,
                                isRunning = true,
                                label = "Coffee Timer"
                            ),
                            autoExpand = false
                        )
                    }
                )
            }

            // Row 3: Volume & Bluetooth Headphones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SimulatorCard(
                    title = "Volume Bar",
                    subtitle = "75% Media",
                    icon = Icons.Default.VolumeUp,
                    accentColor = AppleYellow,
                    modifier = Modifier.weight(1f),
                    testTag = "test_volume_btn",
                    onClick = {
                        stateManager.postEvent(
                            IslandEvent.Volume(
                                volumeLevel = 11,
                                maxVolume = 15,
                                streamType = "Media"
                            ),
                            autoExpand = true,
                            temporaryDurationMs = 3000L
                        )
                    }
                )

                SimulatorCard(
                    title = "AirPods Pro",
                    subtitle = "Connected 95%",
                    icon = Icons.Default.Headphones,
                    accentColor = AppleTeal,
                    modifier = Modifier.weight(1f),
                    testTag = "test_bluetooth_btn",
                    onClick = {
                        stateManager.postEvent(
                            IslandEvent.Connectivity(
                                type = ConnectionType.AIRPODS,
                                deviceName = "AirPods Pro",
                                statusText = "Connected",
                                batteryPct = 95
                            ),
                            autoExpand = true,
                            temporaryDurationMs = 3500L
                        )
                    }
                )
            }

            // Row 4: Notification & Silent/Ring Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SimulatorCard(
                    title = "Notification",
                    subtitle = "WhatsApp Message",
                    icon = Icons.Default.Notifications,
                    accentColor = ApplePurple,
                    modifier = Modifier.weight(1f),
                    testTag = "test_notif_btn",
                    onClick = {
                        stateManager.postEvent(
                            IslandEvent.Notification(
                                appName = "WhatsApp",
                                packageName = "com.whatsapp",
                                title = "Sarah Jenkins",
                                text = "Hey! Are we still meeting for lunch at 12:30?"
                            ),
                            autoExpand = true,
                            temporaryDurationMs = 5000L
                        )
                    }
                )

                SimulatorCard(
                    title = "Silent Switch",
                    subtitle = "Toggle Ringer",
                    icon = Icons.Default.NotificationsOff,
                    accentColor = AppleRed,
                    modifier = Modifier.weight(1f),
                    testTag = "test_ringer_btn",
                    onClick = {
                        stateManager.postEvent(
                            IslandEvent.Ringer(mode = RingerMode.SILENT),
                            autoExpand = true,
                            temporaryDurationMs = 3000L
                        )
                    }
                )
            }

            // Clear Island / Reset button
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { stateManager.clearAllEvents() }
                    .testTag("reset_island_btn"),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF14151B)),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF242732))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CleaningServices,
                        contentDescription = "Reset",
                        tint = IslandTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reset Island to Idle Pill",
                        color = IslandTextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SimulatorCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Card(
        modifier = modifier
            .clickable { onClick() }
            .testTag(testTag),
        colors = CardDefaults.cardColors(containerColor = IslandCard),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, IslandCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column {
                Text(
                    text = title,
                    color = IslandTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = IslandTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}

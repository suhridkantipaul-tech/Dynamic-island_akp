package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.example.model.IslandSettings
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
fun SettingsScreen(
    settings: IslandSettings,
    onSettingsChanged: (IslandSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val hasOverlay = Settings.canDrawOverlays(context)
    val hasNotifListener = NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val isBatteryOptimizedIgnored = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- 1. Permissions Center ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = IslandCard),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, IslandCardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "PERMISSIONS CENTER",
                    color = IslandTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                PermissionRow(
                    title = "Display Over Other Apps",
                    description = "Required to show Dynamic Island above camera cutout",
                    isGranted = hasOverlay,
                    testTag = "perm_overlay_btn",
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                PermissionRow(
                    title = "Notification & Media Access",
                    description = "Required for incoming notifications and live music tracking",
                    isGranted = hasNotifListener,
                    testTag = "perm_notif_btn",
                    onClick = {
                        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        context.startActivity(intent)
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                PermissionRow(
                    title = "Battery Optimization",
                    description = "Keep Dynamic Island active in background without system killing it",
                    isGranted = isBatteryOptimizedIgnored,
                    testTag = "perm_battery_btn",
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- 2. Modular Feature Toggles ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = IslandCard),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, IslandCardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "ISLAND FEATURE MODULES",
                    color = IslandTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                FeatureToggleRow(
                    title = "Music Player Island",
                    subtitle = "Album art, animated waveform, media controls",
                    icon = Icons.Default.MusicNote,
                    color = ApplePink,
                    checked = settings.musicEnabled,
                    testTag = "toggle_music",
                    onCheckedChange = { onSettingsChanged(settings.copy(musicEnabled = it)) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                FeatureToggleRow(
                    title = "Charging Animation",
                    subtitle = "Battery percentage & MagSafe/Fast charging popup",
                    icon = Icons.Default.BatteryChargingFull,
                    color = AppleGreen,
                    checked = settings.chargingEnabled,
                    testTag = "toggle_charging",
                    onCheckedChange = { onSettingsChanged(settings.copy(chargingEnabled = it)) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                FeatureToggleRow(
                    title = "Notification Island",
                    subtitle = "App icons, message previews, quick action",
                    icon = Icons.Default.Notifications,
                    color = ApplePurple,
                    checked = settings.notificationsEnabled,
                    testTag = "toggle_notifications",
                    onCheckedChange = { onSettingsChanged(settings.copy(notificationsEnabled = it)) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                FeatureToggleRow(
                    title = "Incoming Calls",
                    subtitle = "Call banner with answer and decline controls",
                    icon = Icons.Default.Phone,
                    color = AppleBlue,
                    checked = settings.callsEnabled,
                    testTag = "toggle_calls",
                    onCheckedChange = { onSettingsChanged(settings.copy(callsEnabled = it)) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                FeatureToggleRow(
                    title = "Timer & Stopwatch",
                    subtitle = "Live ticking ring and countdown display",
                    icon = Icons.Default.Timer,
                    color = AppleOrange,
                    checked = settings.timerEnabled,
                    testTag = "toggle_timer",
                    onCheckedChange = { onSettingsChanged(settings.copy(timerEnabled = it)) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                FeatureToggleRow(
                    title = "Volume Island",
                    subtitle = "Sleek iOS-style volume slider on key press",
                    icon = Icons.Default.VolumeUp,
                    color = AppleYellow,
                    checked = settings.volumeEnabled,
                    testTag = "toggle_volume",
                    onCheckedChange = { onSettingsChanged(settings.copy(volumeEnabled = it)) }
                )

                Spacer(modifier = Modifier.height(12.dp))

                FeatureToggleRow(
                    title = "Bluetooth & Connectivity",
                    subtitle = "AirPods / Headphones / Wi-Fi connected pill",
                    icon = Icons.Default.Bluetooth,
                    color = AppleTeal,
                    checked = settings.bluetoothEnabled,
                    testTag = "toggle_bluetooth",
                    onCheckedChange = { onSettingsChanged(settings.copy(bluetoothEnabled = it)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- 3. Privacy & Offline Guarantee ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1218)),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E2433))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AppleGreen.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = AppleGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "100% Offline & Personal",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "• No internet connection required\n• Zero analytics, advertising or trackers\n• No cloud servers or accounts\n• All settings and configurations are stored securely and locally on your phone",
                    color = IslandTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    isGranted: Boolean,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF22242D))
            .clickable { onClick() }
            .padding(12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (isGranted) AppleGreen.copy(alpha = 0.2f) else AppleOrange.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isGranted) AppleGreen else AppleOrange,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = IslandTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                color = IslandTextSecondary,
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (isGranted) Color(0xFF1B3521) else Color(0xFF382A1B))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (isGranted) "Granted" else "Grant",
                color = if (isGranted) AppleGreen else AppleOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FeatureToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = title,
                    color = IslandTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = IslandTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = color
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

package com.example.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.model.IslandSettings
import com.example.ui.theme.AppleBlue
import com.example.ui.theme.AppleGreen
import com.example.ui.theme.AppleOrange
import com.example.ui.theme.ApplePink
import com.example.ui.theme.ApplePurple
import com.example.ui.theme.AppleTeal
import com.example.ui.theme.AppleYellow

private data class InstalledAppItem(
    val packageName: String,
    val appName: String
)

@Composable
fun SettingsScreen(
    settings: IslandSettings,
    onSettingsChanged: (IslandSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showAppPickerDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Music Settings
        SettingsSectionCard(title = "MUSIC & MEDIA") {
            FeatureToggleRow(
                title = "Music Island",
                subtitle = "Detect active media players & transport controls",
                icon = Icons.Default.MusicNote,
                color = ApplePink,
                checked = settings.musicEnabled,
                testTag = "toggle_music",
                onCheckedChange = { onSettingsChanged(settings.copy(musicEnabled = it)) }
            )
            if (settings.musicEnabled) {
                SettingsDivider()
                FeatureToggleRow(
                    title = "Show Album Artwork",
                    subtitle = "Display cover art in mini and expanded modes",
                    icon = Icons.Default.MusicNote,
                    color = ApplePink,
                    checked = settings.showAlbumArt,
                    onCheckedChange = { onSettingsChanged(settings.copy(showAlbumArt = it)) }
                )
                SettingsDivider()
                FeatureToggleRow(
                    title = "Live Audio Waveform",
                    subtitle = "Animated equalizer bars during playback",
                    icon = Icons.Default.MusicNote,
                    color = ApplePink,
                    checked = settings.showWaveform,
                    onCheckedChange = { onSettingsChanged(settings.copy(showWaveform = it)) }
                )
            }
        }

        // 2. Call & Privacy Settings
        SettingsSectionCard(title = "CALLS & PRIVACY") {
            FeatureToggleRow(
                title = "Incoming Call Island",
                subtitle = "Show incoming, active & ended call states",
                icon = Icons.Default.Phone,
                color = AppleBlue,
                checked = settings.callsEnabled,
                testTag = "toggle_calls",
                onCheckedChange = { onSettingsChanged(settings.copy(callsEnabled = it)) }
            )
            if (settings.callsEnabled) {
                SettingsDivider()
                FeatureToggleRow(
                    title = "Hide Caller Details",
                    subtitle = "Show generic \"Phone Call\" instead of caller name",
                    icon = Icons.Default.VisibilityOff,
                    color = AppleBlue,
                    checked = settings.hideCallerDetails,
                    onCheckedChange = { onSettingsChanged(settings.copy(hideCallerDetails = it)) }
                )
            }
        }

        // 3. Notifications & App Filter
        SettingsSectionCard(title = "NOTIFICATIONS") {
            FeatureToggleRow(
                title = "Notification Island",
                subtitle = "Expandable notification alerts with app icon",
                icon = Icons.Default.Notifications,
                color = ApplePurple,
                checked = settings.notificationsEnabled,
                testTag = "toggle_notifications",
                onCheckedChange = { onSettingsChanged(settings.copy(notificationsEnabled = it)) }
            )
            if (settings.notificationsEnabled) {
                SettingsDivider()
                FeatureToggleRow(
                    title = "Privacy Content Redaction",
                    subtitle = "Hide message previews inside the island",
                    icon = Icons.Default.VisibilityOff,
                    color = ApplePurple,
                    checked = settings.privacyHideNotifContent,
                    onCheckedChange = { onSettingsChanged(settings.copy(privacyHideNotifContent = it)) }
                )
                SettingsDivider()
                FeatureToggleRow(
                    title = "Filter Specific Apps",
                    subtitle = "Only show notifications from selected apps",
                    icon = Icons.Default.Apps,
                    color = ApplePurple,
                    checked = settings.filterNotificationApps,
                    onCheckedChange = { onSettingsChanged(settings.copy(filterNotificationApps = it)) }
                )
                if (settings.filterNotificationApps) {
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAppPickerDialog = true }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Configure Allowed Apps",
                                color = AppleBlue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${settings.allowedNotificationPackages.size} apps selected",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. Charging, System & Accessories
        SettingsSectionCard(title = "BATTERY & SYSTEM EVENTS") {
            FeatureToggleRow(
                title = "Charging Animation",
                subtitle = "Show battery percentage & full charge alerts",
                icon = Icons.Default.BatteryChargingFull,
                color = AppleGreen,
                checked = settings.chargingEnabled,
                testTag = "toggle_charging",
                onCheckedChange = { onSettingsChanged(settings.copy(chargingEnabled = it)) }
            )
            if (settings.chargingEnabled) {
                SettingsDivider()
                FeatureToggleRow(
                    title = "Charger Unplugged Alert",
                    subtitle = "Briefly show pill when charger is disconnected",
                    icon = Icons.Default.BatteryChargingFull,
                    color = AppleGreen,
                    checked = settings.showDisconnectAlert,
                    onCheckedChange = { onSettingsChanged(settings.copy(showDisconnectAlert = it)) }
                )
            }
            SettingsDivider()
            FeatureToggleRow(
                title = "Volume Indicator",
                subtitle = "Media, ringtone & call volume feedback",
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                color = AppleYellow,
                checked = settings.volumeEnabled,
                testTag = "toggle_volume",
                onCheckedChange = { onSettingsChanged(settings.copy(volumeEnabled = it)) }
            )
            SettingsDivider()
            FeatureToggleRow(
                title = "Bluetooth & Wi-Fi",
                subtitle = "Headphones, accessories & Wi-Fi connection pills",
                icon = Icons.Default.Bluetooth,
                color = AppleTeal,
                checked = settings.bluetoothEnabled,
                testTag = "toggle_bluetooth",
                onCheckedChange = { onSettingsChanged(settings.copy(bluetoothEnabled = it)) }
            )
            SettingsDivider()
            FeatureToggleRow(
                title = "Timer & Ringer Alerts",
                subtitle = "Countdown timers & Silent/Vibrate/Ring switch",
                icon = Icons.Default.Timer,
                color = AppleOrange,
                checked = settings.timerEnabled && settings.systemEventsEnabled,
                testTag = "toggle_timer",
                onCheckedChange = {
                    onSettingsChanged(settings.copy(timerEnabled = it, systemEventsEnabled = it))
                }
            )
            SettingsDivider()
            FeatureToggleRow(
                title = "Lock Screen & Unlock Transition",
                subtitle = "Integrated lock icon on wake & smooth unlock animation",
                icon = Icons.Default.Lock,
                color = AppleBlue,
                checked = settings.lockScreenEnabled,
                testTag = "toggle_lock_screen",
                onCheckedChange = { onSettingsChanged(settings.copy(lockScreenEnabled = it)) }
            )
            SettingsDivider()
            FeatureToggleRow(
                title = "Screen Recording Island",
                subtitle = "Red pulsing dot, live timer & MediaProjection capture",
                icon = Icons.Default.FiberManualRecord,
                color = com.example.ui.theme.AppleRed,
                checked = settings.screenRecordingEnabled,
                testTag = "toggle_screen_recording",
                onCheckedChange = { onSettingsChanged(settings.copy(screenRecordingEnabled = it)) }
            )
            SettingsDivider()
            FeatureToggleRow(
                title = "Privacy Dots (Camera & Mic)",
                subtitle = "Real green indicator when camera or mic hardware is active",
                icon = Icons.Default.PrivacyTip,
                color = AppleGreen,
                checked = settings.privacyIndicatorsEnabled,
                testTag = "toggle_privacy_dots",
                onCheckedChange = { onSettingsChanged(settings.copy(privacyIndicatorsEnabled = it)) }
            )
        }

        // 5. Privacy Guarantee
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = AppleGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Private & Local Only",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Runs 100% locally on your device. No servers, no analytics, no ads, and no hidden network activity.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showAppPickerDialog) {
        AllowedAppsDialog(
            selectedPackages = settings.allowedNotificationPackages,
            onDismiss = { showAppPickerDialog = false },
            onSave = { updatedSet ->
                onSettingsChanged(settings.copy(allowedNotificationPackages = updatedSet))
                showAppPickerDialog = false
            }
        )
    }
}

@Composable
private fun AllowedAppsDialog(
    selectedPackages: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    val context = LocalContext.current
    val pm = context.packageManager
    var searchQuery by remember { mutableStateOf("") }
    var selection by remember { mutableStateOf(selectedPackages) }

    val installedApps = remember {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { resolveInfo ->
                val pkg = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = resolveInfo.loadLabel(pm)?.toString() ?: pkg
                InstalledAppItem(pkg, label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }

    val filtered = remember(searchQuery, installedApps) {
        if (searchQuery.isBlank()) installedApps
        else installedApps.filter {
            it.appName.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Allowed Notification Apps",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val isChecked = selection.contains(app.packageName)
                        val iconBitmap = remember(app.packageName) {
                            try {
                                pm.getApplicationIcon(app.packageName).toBitmap(64, 64).asImageBitmap()
                            } catch (_: Exception) {
                                null
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selection = if (isChecked) selection - app.packageName else selection + app.packageName
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap,
                                    contentDescription = app.appName,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Text(
                                text = app.appName,
                                modifier = Modifier.weight(1f),
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selection = if (checked) selection + app.packageName else selection - app.packageName
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selection) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 8.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    )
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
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
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AppleGreen
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

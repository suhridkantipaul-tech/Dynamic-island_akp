package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.manager.IslandStateManager
import com.example.model.CallStatus
import com.example.model.ConnectionType
import com.example.model.IslandEvent
import com.example.model.IslandMode
import com.example.model.IslandSettings
import com.example.model.RingerMode
import com.example.ui.theme.AppleBlue
import com.example.ui.theme.AppleGreen
import com.example.ui.theme.AppleOrange
import com.example.ui.theme.ApplePink
import com.example.ui.theme.AppleRed
import com.example.ui.theme.AppleTeal
import com.example.ui.theme.IslandInnerSurface
import com.example.ui.theme.IslandTextPrimary
import com.example.ui.theme.IslandTextSecondary
import java.util.Locale

@Composable
fun IslandContent(
    event: IslandEvent?,
    mode: IslandMode,
    settings: IslandSettings,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
    onCollapse: () -> Unit = {}
) {
    if (event == null || mode == IslandMode.IDLE) {
        // Pure OLED black pill over camera cutout with no decorative clutter
        Box(modifier = modifier.fillMaxSize())
        return
    }

    when (mode) {
        IslandMode.MINI, IslandMode.SPLIT -> {
            MiniIslandContent(event = event, settings = settings, modifier = modifier)
        }
        IslandMode.EXPANDED -> {
            ExpandedIslandContent(
                event = event,
                settings = settings,
                onDismiss = onDismiss,
                onCollapse = onCollapse,
                modifier = modifier
            )
        }
        IslandMode.IDLE -> {
            Box(modifier = modifier.fillMaxSize())
        }
    }
}

// ---------------- MINI MODE CONTENT ----------------

@Composable
private fun MiniIslandContent(
    event: IslandEvent,
    settings: IslandSettings,
    modifier: Modifier = Modifier
) {
    if (event is IslandEvent.LockState) {
        MiniLockView(event = event, modifier = modifier)
        return
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        when (event) {
            is IslandEvent.Music -> {
                val miniAlbumBitmap = remember(event.albumArt) { event.albumArt?.asImageBitmap() }
                if (settings.showAlbumArt && miniAlbumBitmap != null) {
                    Image(
                        bitmap = miniAlbumBitmap,
                        contentDescription = event.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(IslandInnerSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "Music",
                            tint = ApplePink,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                if (settings.showWaveform) {
                    WaveformAnimation(
                        isPlaying = event.isPlaying,
                        barCount = 4,
                        barWidth = 2.dp,
                        barSpacing = 1.5.dp,
                        maxHeight = 14.dp,
                        barColor = ApplePink
                    )
                } else {
                    Text(
                        text = event.title,
                        color = IslandTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            is IslandEvent.ScreenRecording -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (event.isRecording) {
                        RecordingPulseDot(dotSize = 8.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Saved",
                            tint = AppleGreen,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (event.isRecording) "REC" else "Saved",
                        color = if (event.isRecording) AppleRed else AppleGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = formatDuration(event.durationSeconds),
                    color = if (event.isRecording) AppleRed else IslandTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            is IslandEvent.PrivacyActivity -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(AppleGreen)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            event.cameraActive && event.micActive -> "Cam & Mic"
                            event.cameraActive -> "Camera"
                            else -> "Mic"
                        },
                        color = AppleGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Icon(
                    imageVector = if (event.cameraActive) Icons.Default.Videocam else Icons.Default.Mic,
                    contentDescription = "Active sensor",
                    tint = AppleGreen,
                    modifier = Modifier.size(14.dp)
                )
            }

            is IslandEvent.Charging -> {
                Text(
                    text = if (event.isDisconnected) "Unplugged" else if (event.isFull) "Full" else "Charging",
                    color = if (event.isDisconnected) IslandTextSecondary else AppleGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${event.batteryPct}%",
                        color = if (event.isDisconnected) IslandTextPrimary else AppleGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Default.BatteryChargingFull,
                        contentDescription = "Battery",
                        tint = if (event.isDisconnected) IslandTextSecondary else AppleGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            is IslandEvent.Notification -> {
                if (event.appIcon != null) {
                    Image(
                        bitmap = event.appIcon.asImageBitmap(),
                        contentDescription = event.appName,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = event.appName,
                        tint = AppleBlue,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Text(
                    text = event.title,
                    color = IslandTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            is IslandEvent.IncomingCall -> {
                val statusColor = when (event.status) {
                    CallStatus.MISSED, CallStatus.ENDED -> AppleRed
                    else -> AppleGreen
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (event.status == CallStatus.ENDED || event.status == CallStatus.MISSED) {
                            Icons.Default.CallEnd
                        } else {
                            Icons.Default.Phone
                        },
                        contentDescription = "Call",
                        tint = statusColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (event.status) {
                            CallStatus.ACTIVE -> formatDuration(event.durationSeconds)
                            CallStatus.ENDED -> "Ended"
                            CallStatus.MISSED -> "Missed"
                            CallStatus.INCOMING -> event.callerName
                        },
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (event.status == CallStatus.ACTIVE || event.status == CallStatus.INCOMING) {
                    WaveformAnimation(
                        isPlaying = true,
                        barCount = 4,
                        barWidth = 2.dp,
                        barSpacing = 1.5.dp,
                        maxHeight = 13.dp,
                        barColor = AppleGreen
                    )
                }
            }

            is IslandEvent.Timer -> {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = "Timer",
                    tint = AppleOrange,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = formatDuration(event.remainingSeconds),
                    color = AppleOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            is IslandEvent.Volume -> {
                Icon(
                    imageVector = if (event.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Volume",
                    tint = IslandTextPrimary,
                    modifier = Modifier.size(14.dp)
                )
                val pct = (event.volumeLevel * 100 / event.maxVolume.coerceAtLeast(1)).coerceIn(0, 100)
                Text(
                    text = "$pct%",
                    color = IslandTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            is IslandEvent.Connectivity -> {
                val icon = when (event.type) {
                    ConnectionType.WIFI -> Icons.Default.Wifi
                    ConnectionType.AUDIO_ACCESSORY -> Icons.Default.Headphones
                    ConnectionType.BLUETOOTH_DEVICE -> Icons.Default.BluetoothConnected
                }
                Icon(
                    imageVector = icon,
                    contentDescription = event.deviceName,
                    tint = AppleTeal,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = event.deviceName,
                    color = IslandTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            is IslandEvent.Ringer -> {
                val (icon, label, color) = when (event.mode) {
                    RingerMode.SILENT -> Triple(Icons.Default.NotificationsOff, "Silent", AppleRed)
                    RingerMode.VIBRATE -> Triple(Icons.Default.Vibration, "Vibrate", AppleOrange)
                    RingerMode.RING -> Triple(Icons.Default.Notifications, "Ring", AppleGreen)
                }
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    color = color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            else -> Unit
        }
    }
}

// Centered Apple-style integrated lock/unlock icon
@Composable
private fun MiniLockView(event: IslandEvent.LockState, modifier: Modifier = Modifier) {
    val iconScale by animateFloatAsState(
        targetValue = if (event.isLocked) 1.0f else 1.12f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "lock_icon_scale"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("mini_lock_view"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (event.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
            contentDescription = if (event.isLocked) "Device Locked" else "Device Unlocked",
            tint = if (event.isLocked) IslandTextPrimary else AppleGreen,
            modifier = Modifier
                .size(17.dp)
                .scale(iconScale)
        )
    }
}

// ---------------- EXPANDED MODE CONTENT ----------------

@Composable
private fun ExpandedIslandContent(
    event: IslandEvent,
    settings: IslandSettings,
    onDismiss: () -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val verticalPadding = when (event) {
        is IslandEvent.Charging,
        is IslandEvent.Volume,
        is IslandEvent.Connectivity,
        is IslandEvent.Ringer,
        is IslandEvent.LockState,
        is IslandEvent.PrivacyActivity -> 14.dp
        else -> 16.dp
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        when (event) {
            is IslandEvent.Music -> ExpandedMusicView(event = event, settings = settings)
            is IslandEvent.ScreenRecording -> ExpandedScreenRecordingView(event = event, onCollapse = onCollapse)
            is IslandEvent.LockState -> ExpandedLockView(event = event)
            is IslandEvent.PrivacyActivity -> ExpandedPrivacyView(event = event)
            is IslandEvent.Charging -> ExpandedChargingView(event = event)
            is IslandEvent.Notification -> ExpandedNotificationView(event = event, onDismiss = onDismiss)
            is IslandEvent.IncomingCall -> ExpandedCallView(event = event, onCollapse = onCollapse)
            is IslandEvent.Timer -> ExpandedTimerView(event = event)
            is IslandEvent.Volume -> ExpandedVolumeView(event = event)
            is IslandEvent.Connectivity -> ExpandedConnectivityView(event = event)
            is IslandEvent.Ringer -> ExpandedRingerView(event = event)
            else -> Unit
        }
    }
}

// 1. Music Expanded (Apple Music Dynamic Island Layout + Interactive Scrubber)
@Composable
private fun ExpandedMusicView(event: IslandEvent.Music, settings: IslandSettings) {
    val context = LocalContext.current
    val stateManager = IslandStateManager.getInstance(context)

    val progressFraction = if (event.durationMs > 0L) {
        (event.progressMs.toFloat() / event.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 300),
        label = "music_progress"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Row: Album Art + Track Metadata + Live Equalizer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { stateManager.openMediaApp() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            val expandedAlbumBitmap = remember(event.albumArt) { event.albumArt?.asImageBitmap() }
            if (settings.showAlbumArt && expandedAlbumBitmap != null) {
                Image(
                    bitmap = expandedAlbumBitmap,
                    contentDescription = event.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(IslandInnerSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = ApplePink,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    color = IslandTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = event.artist,
                    color = IslandTextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (settings.showWaveform) {
                WaveformAnimation(
                    isPlaying = event.isPlaying,
                    barCount = 5,
                    barWidth = 2.5.dp,
                    barSpacing = 2.dp,
                    maxHeight = 18.dp,
                    barColor = ApplePink
                )
            }
        }

        // Middle Row: Interactive Apple-style Scrubber & Timestamps
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .pointerInput(event.durationMs) {
                        if (event.durationMs > 0L) {
                            detectTapGestures { offset ->
                                val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                stateManager.seekTo((event.durationMs * fraction).toLong())
                            }
                        }
                    }
                    .pointerInput(event.durationMs) {
                        if (event.durationMs > 0L) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                stateManager.seekTo((event.durationMs * fraction).toLong())
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF3A3A3C))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.85f))
                    )
                }
            }
            if (event.durationMs > 0L) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatMillis(event.progressMs),
                        color = IslandTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                    val remaining = (event.durationMs - event.progressMs).coerceAtLeast(0L)
                    Text(
                        text = "-${formatMillis(remaining)}",
                        color = IslandTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Bottom Row: Minimalist Apple Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { stateManager.prevTrack() },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("island_music_prev")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = IslandTextPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }

            IconButton(
                onClick = { stateManager.togglePlayPause() },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("island_music_play_pause")
            ) {
                Icon(
                    imageVector = if (event.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (event.isPlaying) "Pause" else "Play",
                    tint = IslandTextPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }

            IconButton(
                onClick = { stateManager.nextTrack() },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("island_music_next")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next track",
                    tint = IslandTextPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

// Screen Recording Expanded (Apple-style pulsing red indicator, live timer & Stop button)
@Composable
private fun ExpandedScreenRecordingView(
    event: IslandEvent.ScreenRecording,
    onCollapse: () -> Unit
) {
    val stateManager = IslandStateManager.getInstance(LocalContext.current)

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (event.isRecording) {
                RecordingPulseDot(dotSize = 14.dp, haloSize = 36.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(AppleGreen.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Recording saved",
                        tint = AppleGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = when {
                        event.isCompleted -> "Recording Saved"
                        event.isSystemRecorder -> "System Recording"
                        else -> "Screen Recording"
                    },
                    color = IslandTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (event.isRecording) {
                        "Capturing • ${formatDuration(event.durationSeconds)}"
                    } else {
                        "Duration • ${formatDuration(event.durationSeconds)}"
                    },
                    color = if (event.isRecording) AppleRed else AppleGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (event.isRecording && !event.isSystemRecorder) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AppleRed)
                    .clickable { stateManager.stopScreenRecording() }
                    .testTag("island_screen_record_stop"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = "Stop recording",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else if (event.isCompleted) {
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(IslandInnerSurface)
                    .clickable { onCollapse() }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Done",
                    color = IslandTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun RecordingPulseDot(
    dotSize: Dp,
    haloSize: Dp = dotSize * 2f
) {
    val pulseTransition = rememberInfiniteTransition(label = "recording_pulse")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.68f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Box(
        modifier = Modifier.size(haloSize),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(haloSize)
                .scale(haloScale)
                .clip(CircleShape)
                .background(AppleRed.copy(alpha = 0.24f))
        )
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .alpha(dotAlpha)
                .background(AppleRed)
        )
    }
}

// Lock State Expanded
@Composable
private fun ExpandedLockView(event: IslandEvent.LockState) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background((if (event.isLocked) IslandTextSecondary else AppleGreen).copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (event.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
                tint = if (event.isLocked) IslandTextPrimary else AppleGreen,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = if (event.isLocked) "Device Locked" else "Unlocked",
                color = IslandTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (event.isLocked) "Waiting for unlock" else "Access granted",
                color = if (event.isLocked) IslandTextSecondary else AppleGreen,
                fontSize = 12.sp
            )
        }
    }
}

// Privacy Activity Expanded (Real Camera / Microphone sensor activity)
@Composable
private fun ExpandedPrivacyView(event: IslandEvent.PrivacyActivity) {
    val label = when {
        event.cameraActive && event.micActive -> "Camera & Microphone Active"
        event.cameraActive -> "Camera Active"
        else -> "Microphone Active"
    }
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppleGreen.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (event.cameraActive) Icons.Default.Videocam else Icons.Default.Mic,
                    contentDescription = null,
                    tint = AppleGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = label,
                    color = IslandTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "An app is using device hardware",
                    color = IslandTextSecondary,
                    fontSize = 12.sp
                )
            }
        }
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(AppleGreen)
        )
    }
}

// 2. Charging Expanded (Minimalist iOS Horizontal Battery Pill)
@Composable
private fun ExpandedChargingView(event: IslandEvent.Charging) {
    val accent = if (event.isDisconnected) IslandTextSecondary else AppleGreen
    val pulseTransition = rememberInfiniteTransition(label = "charge_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = when {
                    event.isDisconnected -> "Charger Disconnected"
                    event.isFull -> "Fully Charged"
                    else -> event.chargeType
                },
                color = IslandTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (event.isDisconnected) "Running on battery" else "Battery level",
                color = IslandTextSecondary,
                fontSize = 12.sp
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${event.batteryPct}%",
                color = accent,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.BatteryChargingFull,
                contentDescription = "Charging status",
                tint = accent,
                modifier = Modifier
                    .size(24.dp)
                    .alpha(if (event.isCharging && !event.isFull) pulseAlpha else 1f)
            )
        }
    }
}

// 3. Notification Expanded (Tap to Open, Dismiss Button, Privacy Aware)
@Composable
private fun ExpandedNotificationView(event: IslandEvent.Notification, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val stateManager = IslandStateManager.getInstance(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clickable {
                stateManager.openNotification(event.contentIntent, event.id)
            },
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (event.appIcon != null) {
                    Image(
                        bitmap = event.appIcon.asImageBitmap(),
                        contentDescription = event.appName,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(AppleBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = event.appName,
                    color = IslandTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss notification",
                    tint = IslandTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = event.title,
                color = IslandTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (event.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = event.text,
                    color = IslandTextPrimary.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// 4. Incoming Call Expanded (Real Call Status, Pulsing Ring, Native Fallback when Restricted)
@Composable
private fun ExpandedCallView(event: IslandEvent.IncomingCall, onCollapse: () -> Unit) {
    val context = LocalContext.current
    val stateManager = IslandStateManager.getInstance(context)

    val incomingPulse = if (event.status == CallStatus.INCOMING) {
        val transition = rememberInfiniteTransition(label = "call_ring_pulse")
        transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ring_alpha"
        ).value
    } else 1f

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { stateManager.openCallScreen() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .then(
                        if (event.status == CallStatus.INCOMING) {
                            Modifier.border(
                                width = 2.dp,
                                color = AppleGreen.copy(alpha = incomingPulse),
                                shape = CircleShape
                            )
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (event.callerPhoto != null) {
                    Image(
                        bitmap = event.callerPhoto.asImageBitmap(),
                        contentDescription = event.callerName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(IslandInnerSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = event.callerName.firstOrNull()?.uppercase() ?: "C",
                            color = IslandTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.callerName,
                    color = IslandTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val subtitle = when (event.status) {
                    CallStatus.INCOMING -> event.callerNumber?.takeIf { it.isNotBlank() } ?: "Incoming Call"
                    CallStatus.ACTIVE -> "Active Call • ${formatDuration(event.durationSeconds)}"
                    CallStatus.ENDED -> "Call Ended • ${formatDuration(event.durationSeconds)}"
                    CallStatus.MISSED -> "Missed Call"
                }
                val subtitleColor = when (event.status) {
                    CallStatus.ACTIVE -> AppleGreen
                    CallStatus.ENDED, CallStatus.MISSED -> AppleRed
                    CallStatus.INCOMING -> IslandTextSecondary
                }
                Text(
                    text = subtitle,
                    color = subtitleColor,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (event.status == CallStatus.ACTIVE) {
                WaveformAnimation(
                    isPlaying = true,
                    barCount = 4,
                    barWidth = 2.dp,
                    barSpacing = 1.5.dp,
                    maxHeight = 16.dp,
                    barColor = AppleGreen
                )
            }
        }

        // Action row: only show Answer/Decline if Android explicitly permits them
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (event.status) {
                CallStatus.INCOMING -> {
                    if (event.canDeclineDirectly || event.canAnswerDirectly) {
                        if (event.canDeclineDirectly) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(AppleRed)
                                    .clickable { stateManager.declineCall() }
                                    .testTag("call_decline_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CallEnd,
                                    contentDescription = "Decline call",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        if (event.canAnswerDirectly) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(AppleGreen)
                                    .clickable { stateManager.answerCall() }
                                    .testTag("call_answer_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = "Answer call",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    } else {
                        // Android restricted direct call control: open native Phone UI
                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(AppleGreen)
                                .clickable { stateManager.openCallScreen() }
                                .padding(horizontal = 18.dp)
                                .testTag("call_open_native_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Open Call",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                CallStatus.ACTIVE -> {
                    if (event.canDeclineDirectly) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(AppleRed)
                                .clickable { stateManager.declineCall() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CallEnd,
                                contentDescription = "End call",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(21.dp))
                                .background(IslandInnerSurface)
                                .clickable { stateManager.openCallScreen() }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Return to Call",
                                color = AppleGreen,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                CallStatus.ENDED, CallStatus.MISSED -> {
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(IslandInnerSurface)
                            .clickable { onCollapse() }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Dismiss",
                            color = IslandTextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

// 5. Timer Expanded
@Composable
private fun ExpandedTimerView(event: IslandEvent.Timer) {
    val stateManager = IslandStateManager.getInstance(LocalContext.current)

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(IslandInnerSurface)
                    .clickable { stateManager.resetTimer() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel timer",
                    tint = IslandTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AppleOrange.copy(alpha = 0.22f))
                    .clickable { stateManager.toggleTimer() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (event.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (event.isRunning) "Pause timer" else "Resume timer",
                    tint = AppleOrange,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = event.label,
                color = AppleOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = formatDuration(event.remainingSeconds),
                color = AppleOrange,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// 6. Volume Expanded
@Composable
private fun ExpandedVolumeView(event: IslandEvent.Volume) {
    val pct = (event.volumeLevel.toFloat() / event.maxVolume.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedPct by animateFloatAsState(
        targetValue = pct,
        animationSpec = spring(stiffness = 450f),
        label = "vol_pct"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (event.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = IslandTextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = event.streamType,
                    color = IslandTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "${(pct * 100).toInt()}%",
                color = IslandTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF3A3A3C))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedPct)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White)
            )
        }
    }
}

// 7. Connectivity Expanded
@Composable
private fun ExpandedConnectivityView(event: IslandEvent.Connectivity) {
    val icon = when (event.type) {
        ConnectionType.WIFI -> Icons.Default.Wifi
        ConnectionType.AUDIO_ACCESSORY -> Icons.Default.Headphones
        ConnectionType.BLUETOOTH_DEVICE -> Icons.Default.BluetoothConnected
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(AppleTeal.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppleTeal,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = event.deviceName,
                    color = IslandTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = event.statusText,
                    color = AppleTeal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (event.batteryPct != null) {
            Text(
                text = "${event.batteryPct}%",
                color = AppleGreen,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// 8. Ringer Expanded
@Composable
private fun ExpandedRingerView(event: IslandEvent.Ringer) {
    val (icon, title, subtitle, color) = when (event.mode) {
        RingerMode.SILENT -> Quad(Icons.Default.NotificationsOff, "Silent Mode", "Sound muted", AppleRed)
        RingerMode.VIBRATE -> Quad(Icons.Default.Vibration, "Vibrate Mode", "Haptics active", AppleOrange)
        RingerMode.RING -> Quad(Icons.Default.Notifications, "Ring Mode", "Sound active", AppleGreen)
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                color = IslandTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = IslandTextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun formatDuration(totalSeconds: Int): String {
    val mins = (totalSeconds.coerceAtLeast(0)) / 60
    val secs = (totalSeconds.coerceAtLeast(0)) % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

private fun formatMillis(ms: Long): String {
    val totalSecs = (ms / 1000L).toInt().coerceAtLeast(0)
    return formatDuration(totalSecs)
}

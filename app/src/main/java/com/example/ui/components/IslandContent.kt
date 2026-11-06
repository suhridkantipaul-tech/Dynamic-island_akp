package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.manager.IslandStateManager
import com.example.model.ConnectionType
import com.example.model.IslandEvent
import com.example.model.IslandMode
import com.example.model.RingerMode
import com.example.ui.theme.AppleBlue
import com.example.ui.theme.AppleGreen
import com.example.ui.theme.AppleOrange
import com.example.ui.theme.ApplePink
import com.example.ui.theme.AppleRed
import com.example.ui.theme.AppleTeal
import com.example.ui.theme.AppleYellow
import com.example.ui.theme.IslandTextPrimary
import com.example.ui.theme.IslandTextSecondary
import java.util.Locale

@Composable
fun IslandContent(
    event: IslandEvent?,
    mode: IslandMode,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {}
) {
    if (event == null || mode == IslandMode.IDLE) {
        IdlePillContent(modifier = modifier)
        return
    }

    when (mode) {
        IslandMode.MINI -> {
            MiniIslandContent(event = event, modifier = modifier)
        }
        IslandMode.SPLIT -> {
            MiniIslandContent(event = event, modifier = modifier)
        }
        IslandMode.EXPANDED -> {
            ExpandedIslandContent(event = event, onDismiss = onDismiss, modifier = modifier)
        }
        IslandMode.IDLE -> {
            IdlePillContent(modifier = modifier)
        }
    }
}

// ---------------- MINI MODE CONTENT ----------------

@Composable
private fun MiniIslandContent(event: IslandEvent, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        when (event) {
            is IslandEvent.Music -> {
                // Left: Mini artwork
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.linearGradient(listOf(ApplePink, AppleOrange))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Music",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }

                // Right: Animated equalizer waveform
                WaveformAnimation(
                    isPlaying = event.isPlaying,
                    modifier = Modifier.padding(end = 2.dp)
                )
            }

            is IslandEvent.Charging -> {
                // Left: Percentage
                Text(
                    text = "${event.batteryPct}%",
                    color = AppleGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                // Right: Pulsing lightning bolt
                val infiniteTransition = rememberInfiniteTransition(label = "bolt_pulse")
                val scale by infiniteTransition.animateFloat(
                    initialValue = 0.9f,
                    targetValue = 1.15f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "scale"
                )
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = "Charging",
                    tint = AppleGreen,
                    modifier = Modifier
                        .size(16.dp)
                        .scale(scale)
                )
            }

            is IslandEvent.Notification -> {
                // Left: App icon or mini glyph
                if (event.appIcon != null) {
                    Image(
                        bitmap = event.appIcon.asImageBitmap(),
                        contentDescription = event.appName,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(AppleBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }

                // Right: Snippet title
                Text(
                    text = event.title.take(12),
                    color = IslandTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            is IslandEvent.IncomingCall -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "Call",
                        tint = AppleGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (event.isAnswered) "In Call" else "Incoming",
                        color = AppleGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                WaveformAnimation(
                    isPlaying = true,
                    barColors = listOf(AppleGreen, Color.White),
                    modifier = Modifier.padding(end = 2.dp)
                )
            }

            is IslandEvent.Timer -> {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = "Timer",
                    tint = AppleOrange,
                    modifier = Modifier.size(14.dp)
                )

                val mins = event.remainingSeconds / 60
                val secs = event.remainingSeconds % 60
                Text(
                    text = String.format(Locale.US, "%d:%02d", mins, secs),
                    color = AppleOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            is IslandEvent.Volume -> {
                Icon(
                    imageVector = Icons.Default.VolumeUp,
                    contentDescription = "Volume",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )

                Text(
                    text = "${(event.volumeLevel * 100 / event.maxVolume.coerceAtLeast(1))}%",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            is IslandEvent.Connectivity -> {
                Icon(
                    imageVector = if (event.type == ConnectionType.WIFI) Icons.Default.Wifi else Icons.Default.Headphones,
                    contentDescription = "Connected",
                    tint = AppleTeal,
                    modifier = Modifier.size(14.dp)
                )

                Text(
                    text = event.deviceName.take(12),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            is IslandEvent.Ringer -> {
                val isSilent = event.mode == RingerMode.SILENT
                Icon(
                    imageVector = if (isSilent) Icons.Default.NotificationsOff else Icons.Default.Notifications,
                    contentDescription = null,
                    tint = if (isSilent) AppleRed else AppleGreen,
                    modifier = Modifier.size(14.dp)
                )

                Text(
                    text = if (isSilent) "Silent" else "Ring",
                    color = if (isSilent) AppleRed else AppleGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            else -> {
                Spacer(modifier = Modifier.size(1.dp))
            }
        }
    }
}

// ---------------- EXPANDED MODE CONTENT ----------------

@Composable
private fun ExpandedIslandContent(
    event: IslandEvent,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        when (event) {
            is IslandEvent.Music -> ExpandedMusicView(event = event)
            is IslandEvent.Charging -> ExpandedChargingView(event = event)
            is IslandEvent.Notification -> ExpandedNotificationView(event = event, onDismiss = onDismiss)
            is IslandEvent.IncomingCall -> ExpandedCallView(event = event)
            is IslandEvent.Timer -> ExpandedTimerView(event = event)
            is IslandEvent.Volume -> ExpandedVolumeView(event = event)
            is IslandEvent.Connectivity -> ExpandedConnectivityView(event = event)
            is IslandEvent.Ringer -> ExpandedRingerView(event = event)
            else -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Dynamic Island Active", color = Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}

// 1. Music Expanded
@Composable
private fun ExpandedMusicView(event: IslandEvent.Music) {
    val stateManager = IslandStateManager.getInstance(androidx.compose.ui.platform.LocalContext.current)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album Art
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF8A2387), Color(0xFFE94057), Color(0xFFF27121)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    color = IslandTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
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

            WaveformAnimation(
                isPlaying = event.isPlaying,
                barColors = listOf(ApplePink, AppleOrange),
                maxHeight = 22.dp,
                barCount = 5
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Progress bar
        LinearProgressIndicator(
            progress = { 0.45f },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = Color.White,
            trackColor = Color(0xFF333336)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { stateManager.prevTrack() }) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Previous",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { stateManager.togglePlayPause() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (event.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (event.isPlaying) "Pause" else "Play",
                    tint = Color.Black,
                    modifier = Modifier.size(28.dp)
                )
            }

            IconButton(onClick = { stateManager.nextTrack() }) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

// 2. Charging Expanded
@Composable
private fun ExpandedChargingView(event: IslandEvent.Charging) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = AppleGreen,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (event.isFull) "Fully Charged" else event.chargeType,
                    color = AppleGreen,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Battery level is at ${event.batteryPct}%",
                color = IslandTextSecondary,
                fontSize = 13.sp
            )
        }

        // Circular battery gauge
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(60.dp)) {
            CircularProgressIndicator(
                progress = { (event.batteryPct / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxSize(),
                color = AppleGreen,
                trackColor = Color(0xFF223825),
                strokeWidth = 6.dp
            )
            Text(
                text = "${event.batteryPct}%",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// 3. Notification Expanded
@Composable
private fun ExpandedNotificationView(event: IslandEvent.Notification, onDismiss: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (event.appIcon != null) {
                    Image(
                        bitmap = event.appIcon.asImageBitmap(),
                        contentDescription = event.appName,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(AppleBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = event.appName.uppercase(),
                    color = IslandTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss",
                    tint = IslandTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = event.title,
            color = IslandTextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = event.text,
            color = Color(0xFFD1D1D6),
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// 4. Incoming Call Expanded
@Composable
private fun ExpandedCallView(event: IslandEvent.IncomingCall) {
    val stateManager = IslandStateManager.getInstance(androidx.compose.ui.platform.LocalContext.current)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2C2C2E)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = event.callerName.take(1).uppercase(),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.callerName,
                    color = IslandTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (event.isAnswered) "iPhone Call • Connected" else "iPhone Call",
                    color = IslandTextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Decline Button (Red)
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
                    contentDescription = "Decline",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            if (!event.isAnswered) {
                // Accept Button (Green)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(AppleGreen)
                        .clickable { stateManager.answerCall() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "Accept",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

// 5. Timer Expanded
@Composable
private fun ExpandedTimerView(event: IslandEvent.Timer) {
    val stateManager = IslandStateManager.getInstance(androidx.compose.ui.platform.LocalContext.current)
    val mins = event.remainingSeconds / 60
    val secs = event.remainingSeconds % 60
    val progress = if (event.totalSeconds > 0) {
        event.remainingSeconds.toFloat() / event.totalSeconds
    } else 1f

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = event.label,
                color = IslandTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = String.format(Locale.US, "%d:%02d", mins, secs),
                color = AppleOrange,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // Stop / Reset
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2C2C2E))
                    .clickable { stateManager.resetTimer() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Stop",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Pause / Play
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppleOrange)
                    .clickable { stateManager.toggleTimer() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (event.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (event.isRunning) "Pause" else "Start",
                    tint = Color.Black,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

// 6. Volume Expanded
@Composable
private fun ExpandedVolumeView(event: IslandEvent.Volume) {
    val pct = (event.volumeLevel.toFloat() / event.maxVolume.coerceAtLeast(1)).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.VolumeUp,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${event.streamType} Volume",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "${(pct * 100).toInt()}%",
                color = IslandTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Large rounded volume bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF2C2C2E))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct)
                    .fillMaxSize()
                    .background(Color.White)
            )
        }
    }
}

// 7. Connectivity Expanded
@Composable
private fun ExpandedConnectivityView(event: IslandEvent.Connectivity) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(AppleTeal.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (event.type == ConnectionType.WIFI) Icons.Default.Wifi else Icons.Default.Headphones,
                contentDescription = null,
                tint = AppleTeal,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.deviceName,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = event.statusText,
                color = AppleTeal,
                fontSize = 13.sp
            )
        }

        if (event.batteryPct != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF2C2C2E))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${event.batteryPct}%",
                    color = AppleGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// 8. Ringer Expanded
@Composable
private fun ExpandedRingerView(event: IslandEvent.Ringer) {
    val isSilent = event.mode == RingerMode.SILENT

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background((if (isSilent) AppleRed else AppleGreen).copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSilent) Icons.Default.NotificationsOff else Icons.Default.Notifications,
                contentDescription = null,
                tint = if (isSilent) AppleRed else AppleGreen,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text(
                text = if (isSilent) "Silent Mode" else "Ring Mode",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isSilent) "Calls and alerts are muted" else "Calls and alerts will sound",
                color = IslandTextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

// Idle Pill
@Composable
private fun IdlePillContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        // Authentic black pill with subtle center camera aperture simulation
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(Color(0xFF0F1015))
                .border(1.dp, Color(0xFF1E2028), CircleShape)
        )
    }
}

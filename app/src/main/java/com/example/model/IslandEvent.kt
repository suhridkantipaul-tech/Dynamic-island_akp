package com.example.model

import android.app.PendingIntent
import android.graphics.Bitmap
import android.os.SystemClock

sealed interface IslandEvent {
    val id: String
    val priority: Int // higher priority takes over primary island display

    data class Music(
        override val id: String = "music",
        override val priority: Int = 50,
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val albumArt: Bitmap? = null,
        val packageName: String? = null,
        val appName: String? = null,
        val progressMs: Long = 0L,
        val durationMs: Long = 0L,
        val lastPositionUpdateMs: Long = SystemClock.elapsedRealtime(),
        val playbackSpeed: Float = 1f
    ) : IslandEvent

    data class Charging(
        override val id: String = "charging",
        override val priority: Int = 85,
        val batteryPct: Int,
        val isCharging: Boolean,
        val chargeType: String = "Charging",
        val isFull: Boolean = false,
        val isDisconnected: Boolean = false
    ) : IslandEvent

    data class Notification(
        override val id: String = "notification",
        override val priority: Int = 75,
        val notificationKey: String = "",
        val appName: String,
        val packageName: String,
        val title: String,
        val text: String,
        val appIcon: Bitmap? = null,
        val contentIntent: PendingIntent? = null,
        val isPrivateRedacted: Boolean = false,
        val postTime: Long = System.currentTimeMillis()
    ) : IslandEvent

    data class IncomingCall(
        override val id: String = "call",
        override val priority: Int = 100,
        val callerName: String,
        val callerNumber: String? = null,
        val callerPhoto: Bitmap? = null,
        val status: CallStatus = CallStatus.INCOMING,
        val startTimeMs: Long = 0L,
        val durationSeconds: Int = 0,
        val canAnswerDirectly: Boolean = false,
        val canDeclineDirectly: Boolean = false,
        val contentIntent: PendingIntent? = null,
        val isPrivateRedacted: Boolean = false
    ) : IslandEvent

    data class ScreenRecording(
        override val id: String = "screen_recording",
        override val priority: Int = 92,
        val isRecording: Boolean,
        val isCompleted: Boolean = false,
        val isSystemRecorder: Boolean = false,
        val startTimeMs: Long = 0L,
        val durationSeconds: Int = 0
    ) : IslandEvent

    data class LockState(
        override val id: String = "lock",
        override val priority: Int = 95,
        val isLocked: Boolean,
        val justUnlocked: Boolean = false
    ) : IslandEvent

    data class PrivacyActivity(
        override val id: String = "privacy",
        override val priority: Int = 40,
        val cameraActive: Boolean = false,
        val micActive: Boolean = false
    ) : IslandEvent

    data class Timer(
        override val id: String = "timer",
        override val priority: Int = 60,
        val remainingSeconds: Int,
        val totalSeconds: Int,
        val isRunning: Boolean,
        val label: String = "Timer"
    ) : IslandEvent

    data class Stopwatch(
        override val id: String = "stopwatch",
        override val priority: Int = 55,
        val elapsedMillis: Long,
        val isRunning: Boolean
    ) : IslandEvent

    data class Volume(
        override val id: String = "volume",
        override val priority: Int = 90,
        val volumeLevel: Int,
        val maxVolume: Int = 15,
        val streamType: String = "Media",
        val isMuted: Boolean = false
    ) : IslandEvent

    data class Connectivity(
        override val id: String = "connectivity",
        override val priority: Int = 80,
        val type: ConnectionType,
        val deviceName: String,
        val statusText: String,
        val batteryPct: Int? = null
    ) : IslandEvent

    data class Ringer(
        override val id: String = "ringer",
        override val priority: Int = 88,
        val mode: RingerMode
    ) : IslandEvent
}

enum class CallStatus {
    INCOMING,
    ACTIVE,
    ENDED,
    MISSED
}

enum class ConnectionType {
    AUDIO_ACCESSORY,
    BLUETOOTH_DEVICE,
    WIFI
}

enum class RingerMode {
    SILENT,
    VIBRATE,
    RING
}

package com.example.model

import android.graphics.Bitmap

sealed interface IslandEvent {
    val id: String
    val priority: Int // higher priority takes over primary island display

    data class Music(
        override val id: String = "music",
        override val priority: Int = 50,
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val albumArtUri: String? = null,
        val progressMs: Long = 0,
        val durationMs: Long = 180_000L
    ) : IslandEvent

    data class Charging(
        override val id: String = "charging",
        override val priority: Int = 85,
        val batteryPct: Int,
        val isCharging: Boolean,
        val chargeType: String = "Fast Charging",
        val isFull: Boolean = false
    ) : IslandEvent

    data class Notification(
        override val id: String = "notification_${System.currentTimeMillis()}",
        override val priority: Int = 75,
        val appName: String,
        val packageName: String,
        val title: String,
        val text: String,
        val appIcon: Bitmap? = null,
        val postTime: Long = System.currentTimeMillis()
    ) : IslandEvent

    data class IncomingCall(
        override val id: String = "call",
        override val priority: Int = 100,
        val callerName: String,
        val callerNumber: String,
        val isAnswered: Boolean = false,
        val durationSeconds: Int = 0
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
        val isRunning: Boolean,
        val laps: List<Long> = emptyList()
    ) : IslandEvent

    data class Volume(
        override val id: String = "volume",
        override val priority: Int = 90,
        val volumeLevel: Int,
        val maxVolume: Int = 15,
        val streamType: String = "Media"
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

    data class Flashlight(
        override val id: String = "flashlight",
        override val priority: Int = 40,
        val isOn: Boolean
    ) : IslandEvent

    data class Navigation(
        override val id: String = "navigation",
        override val priority: Int = 70,
        val instruction: String,
        val distance: String,
        val iconType: String = "turn_right"
    ) : IslandEvent
}

enum class ConnectionType {
    AIRPODS,
    BLUETOOTH_HEADPHONES,
    BLUETOOTH_DEVICE,
    WIFI,
    HOTSPOT
}

enum class RingerMode {
    SILENT,
    VIBRATE,
    RING
}

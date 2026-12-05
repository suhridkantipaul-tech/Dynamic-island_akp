package com.example.model

data class IslandSettings(
    val isOverlayEnabled: Boolean = false,
    val hideIdlePill: Boolean = false,
    val keepVisibleInLandscape: Boolean = true,
    // Notch alignment & sizing
    val xOffsetDp: Int = 0,
    val yOffsetDp: Int = 10,
    val pillWidthDp: Int = 122,
    val pillHeightDp: Int = 34,
    val cornerRadiusDp: Int = 17,
    val expandedWidthDp: Int = 356,
    val notchPosition: String = "Center", // "Center", "Left", "Right"
    // Animation & Feedback
    val animationSpeed: String = "Apple Smooth", // "Apple Smooth", "Snappy", "Gentle"
    val hapticEnabled: Boolean = true,
    val hapticStrength: String = "Light", // "Light", "Medium", "Strong"
    val autoCollapseSeconds: Int = 5,
    // Music settings
    val musicEnabled: Boolean = true,
    val showAlbumArt: Boolean = true,
    val showWaveform: Boolean = true,
    // Call settings
    val callsEnabled: Boolean = true,
    val hideCallerDetails: Boolean = false,
    // Notification settings
    val notificationsEnabled: Boolean = true,
    val privacyHideNotifContent: Boolean = false,
    val filterNotificationApps: Boolean = false,
    val allowedNotificationPackages: Set<String> = emptySet(),
    // Charging & System settings
    val chargingEnabled: Boolean = true,
    val showDisconnectAlert: Boolean = false,
    val timerEnabled: Boolean = true,
    val volumeEnabled: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val systemEventsEnabled: Boolean = true,
    // Lock Screen, Screen Recording & Privacy Indicators
    val lockScreenEnabled: Boolean = true,
    val screenRecordingEnabled: Boolean = true,
    val privacyIndicatorsEnabled: Boolean = true
)

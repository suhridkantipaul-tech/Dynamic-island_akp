package com.example.model

data class IslandSettings(
    val isOverlayEnabled: Boolean = false,
    // Notch alignment & sizing
    val xOffsetDp: Int = 0,
    val yOffsetDp: Int = 12,
    val pillWidthDp: Int = 125,
    val pillHeightDp: Int = 36,
    val cornerRadiusDp: Int = 18,
    val expandedWidthDp: Int = 360,
    val notchPosition: String = "Center", // "Center", "Left", "Right"
    // Animation & Feedback
    val animationSpeed: String = "Apple Smooth", // "Apple Smooth", "Snappy", "Bouncy"
    val hapticEnabled: Boolean = true,
    val hapticStrength: String = "Medium", // "Light", "Medium", "Strong"
    val autoCollapseSeconds: Int = 5,
    // Feature toggles
    val musicEnabled: Boolean = true,
    val chargingEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val callsEnabled: Boolean = true,
    val timerEnabled: Boolean = true,
    val volumeEnabled: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val systemEventsEnabled: Boolean = true
)

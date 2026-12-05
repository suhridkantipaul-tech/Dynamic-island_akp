package com.example.model

enum class IslandMode {
    IDLE,      // Standard compact pill over camera hole
    MINI,      // Event active in compact pill with left & right live indicators
    SPLIT,     // Dual pills (primary on left, circular secondary on right)
    EXPANDED   // Full rich card with expanded controls and actions
}

data class PrivacyIndicators(
    val cameraActive: Boolean = false,
    val micActive: Boolean = false,
    val screenRecordingActive: Boolean = false
) {
    val hasAnyActive: Boolean
        get() = cameraActive || micActive || screenRecordingActive

    val hasSensorActive: Boolean
        get() = cameraActive || micActive
}

data class IslandState(
    val mode: IslandMode = IslandMode.IDLE,
    val primaryEvent: IslandEvent? = null,
    val secondaryEvent: IslandEvent? = null,
    val privacyIndicators: PrivacyIndicators = PrivacyIndicators(),
    val isDeviceLocked: Boolean = false,
    val isTouched: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis()
)

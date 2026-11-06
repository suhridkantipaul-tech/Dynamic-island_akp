package com.example.model

enum class IslandMode {
    IDLE,      // Standard compact pill over camera hole
    MINI,      // Event active in compact pill with left & right live indicators
    SPLIT,     // Dual pills (primary on left, circular secondary on right)
    EXPANDED   // Full rich card with expanded controls and actions
}

data class IslandState(
    val mode: IslandMode = IslandMode.IDLE,
    val primaryEvent: IslandEvent? = null,
    val secondaryEvent: IslandEvent? = null,
    val isTouched: Boolean = false,
    val lastUpdated: Long = System.currentTimeMillis()
)

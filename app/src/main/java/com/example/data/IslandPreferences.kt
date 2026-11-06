package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.IslandSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class IslandPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("dynamic_island_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<IslandSettings> = _settings.asStateFlow()

    private fun loadSettings(): IslandSettings {
        return IslandSettings(
            isOverlayEnabled = prefs.getBoolean(KEY_OVERLAY_ENABLED, false),
            xOffsetDp = prefs.getInt(KEY_X_OFFSET, 0),
            yOffsetDp = prefs.getInt(KEY_Y_OFFSET, 12),
            pillWidthDp = prefs.getInt(KEY_PILL_WIDTH, 125),
            pillHeightDp = prefs.getInt(KEY_PILL_HEIGHT, 36),
            cornerRadiusDp = prefs.getInt(KEY_CORNER_RADIUS, 18),
            expandedWidthDp = prefs.getInt(KEY_EXPANDED_WIDTH, 360),
            notchPosition = prefs.getString(KEY_NOTCH_POS, "Center") ?: "Center",
            animationSpeed = prefs.getString(KEY_ANIM_SPEED, "Apple Smooth") ?: "Apple Smooth",
            hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true),
            hapticStrength = prefs.getString(KEY_HAPTIC_STRENGTH, "Medium") ?: "Medium",
            autoCollapseSeconds = prefs.getInt(KEY_AUTO_COLLAPSE, 5),
            musicEnabled = prefs.getBoolean(KEY_FEAT_MUSIC, true),
            chargingEnabled = prefs.getBoolean(KEY_FEAT_CHARGING, true),
            notificationsEnabled = prefs.getBoolean(KEY_FEAT_NOTIFS, true),
            callsEnabled = prefs.getBoolean(KEY_FEAT_CALLS, true),
            timerEnabled = prefs.getBoolean(KEY_FEAT_TIMER, true),
            volumeEnabled = prefs.getBoolean(KEY_FEAT_VOLUME, true),
            bluetoothEnabled = prefs.getBoolean(KEY_FEAT_BT, true),
            systemEventsEnabled = prefs.getBoolean(KEY_FEAT_SYSTEM, true)
        )
    }

    fun updateSettings(newSettings: IslandSettings) {
        prefs.edit().apply {
            putBoolean(KEY_OVERLAY_ENABLED, newSettings.isOverlayEnabled)
            putInt(KEY_X_OFFSET, newSettings.xOffsetDp)
            putInt(KEY_Y_OFFSET, newSettings.yOffsetDp)
            putInt(KEY_PILL_WIDTH, newSettings.pillWidthDp)
            putInt(KEY_PILL_HEIGHT, newSettings.pillHeightDp)
            putInt(KEY_CORNER_RADIUS, newSettings.cornerRadiusDp)
            putInt(KEY_EXPANDED_WIDTH, newSettings.expandedWidthDp)
            putString(KEY_NOTCH_POS, newSettings.notchPosition)
            putString(KEY_ANIM_SPEED, newSettings.animationSpeed)
            putBoolean(KEY_HAPTIC_ENABLED, newSettings.hapticEnabled)
            putString(KEY_HAPTIC_STRENGTH, newSettings.hapticStrength)
            putInt(KEY_AUTO_COLLAPSE, newSettings.autoCollapseSeconds)
            putBoolean(KEY_FEAT_MUSIC, newSettings.musicEnabled)
            putBoolean(KEY_FEAT_CHARGING, newSettings.chargingEnabled)
            putBoolean(KEY_FEAT_NOTIFS, newSettings.notificationsEnabled)
            putBoolean(KEY_FEAT_CALLS, newSettings.callsEnabled)
            putBoolean(KEY_FEAT_TIMER, newSettings.timerEnabled)
            putBoolean(KEY_FEAT_VOLUME, newSettings.volumeEnabled)
            putBoolean(KEY_FEAT_BT, newSettings.bluetoothEnabled)
            putBoolean(KEY_FEAT_SYSTEM, newSettings.systemEventsEnabled)
            apply()
        }
        _settings.value = newSettings
    }

    companion object {
        private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
        private const val KEY_X_OFFSET = "x_offset"
        private const val KEY_Y_OFFSET = "y_offset"
        private const val KEY_PILL_WIDTH = "pill_width"
        private const val KEY_PILL_HEIGHT = "pill_height"
        private const val KEY_CORNER_RADIUS = "corner_radius"
        private const val KEY_EXPANDED_WIDTH = "expanded_width"
        private const val KEY_NOTCH_POS = "notch_pos"
        private const val KEY_ANIM_SPEED = "anim_speed"
        private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
        private const val KEY_HAPTIC_STRENGTH = "haptic_strength"
        private const val KEY_AUTO_COLLAPSE = "auto_collapse"
        private const val KEY_FEAT_MUSIC = "feat_music"
        private const val KEY_FEAT_CHARGING = "feat_charging"
        private const val KEY_FEAT_NOTIFS = "feat_notifs"
        private const val KEY_FEAT_CALLS = "feat_calls"
        private const val KEY_FEAT_TIMER = "feat_timer"
        private const val KEY_FEAT_VOLUME = "feat_volume"
        private const val KEY_FEAT_BT = "feat_bt"
        private const val KEY_FEAT_SYSTEM = "feat_system"

        @Volatile
        private var instance: IslandPreferences? = null

        fun getInstance(context: Context): IslandPreferences {
            return instance ?: synchronized(this) {
                instance ?: IslandPreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}

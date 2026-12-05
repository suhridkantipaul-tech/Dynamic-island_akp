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
        val allowedSet = prefs.getStringSet(KEY_ALLOWED_NOTIF_PKGS, emptySet())?.toSet() ?: emptySet()
        return IslandSettings(
            isOverlayEnabled = prefs.getBoolean(KEY_OVERLAY_ENABLED, false),
            hideIdlePill = prefs.getBoolean(KEY_HIDE_IDLE_PILL, false),
            keepVisibleInLandscape = prefs.getBoolean(KEY_KEEP_LANDSCAPE, true),
            xOffsetDp = prefs.getInt(KEY_X_OFFSET, 0),
            yOffsetDp = prefs.getInt(KEY_Y_OFFSET, 10),
            pillWidthDp = prefs.getInt(KEY_PILL_WIDTH, 122),
            pillHeightDp = prefs.getInt(KEY_PILL_HEIGHT, 34),
            cornerRadiusDp = prefs.getInt(KEY_CORNER_RADIUS, 17),
            expandedWidthDp = prefs.getInt(KEY_EXPANDED_WIDTH, 356),
            notchPosition = prefs.getString(KEY_NOTCH_POS, "Center") ?: "Center",
            animationSpeed = prefs.getString(KEY_ANIM_SPEED, "Apple Smooth") ?: "Apple Smooth",
            hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true),
            hapticStrength = prefs.getString(KEY_HAPTIC_STRENGTH, "Light") ?: "Light",
            autoCollapseSeconds = prefs.getInt(KEY_AUTO_COLLAPSE, 5),
            musicEnabled = prefs.getBoolean(KEY_FEAT_MUSIC, true),
            showAlbumArt = prefs.getBoolean(KEY_SHOW_ALBUM_ART, true),
            showWaveform = prefs.getBoolean(KEY_SHOW_WAVEFORM, true),
            callsEnabled = prefs.getBoolean(KEY_FEAT_CALLS, true),
            hideCallerDetails = prefs.getBoolean(KEY_HIDE_CALLER_DETAILS, false),
            notificationsEnabled = prefs.getBoolean(KEY_FEAT_NOTIFS, true),
            privacyHideNotifContent = prefs.getBoolean(KEY_PRIVACY_HIDE_NOTIF, false),
            filterNotificationApps = prefs.getBoolean(KEY_FILTER_NOTIF_APPS, false),
            allowedNotificationPackages = allowedSet,
            chargingEnabled = prefs.getBoolean(KEY_FEAT_CHARGING, true),
            showDisconnectAlert = prefs.getBoolean(KEY_SHOW_DISCONNECT_ALERT, false),
            timerEnabled = prefs.getBoolean(KEY_FEAT_TIMER, true),
            volumeEnabled = prefs.getBoolean(KEY_FEAT_VOLUME, true),
            bluetoothEnabled = prefs.getBoolean(KEY_FEAT_BT, true),
            systemEventsEnabled = prefs.getBoolean(KEY_FEAT_SYSTEM, true),
            lockScreenEnabled = prefs.getBoolean(KEY_FEAT_LOCK, true),
            screenRecordingEnabled = prefs.getBoolean(KEY_FEAT_RECORDING, true),
            privacyIndicatorsEnabled = prefs.getBoolean(KEY_FEAT_PRIVACY_DOTS, true)
        )
    }

    fun updateSettings(newSettings: IslandSettings) {
        prefs.edit().apply {
            putBoolean(KEY_OVERLAY_ENABLED, newSettings.isOverlayEnabled)
            putBoolean(KEY_HIDE_IDLE_PILL, newSettings.hideIdlePill)
            putBoolean(KEY_KEEP_LANDSCAPE, newSettings.keepVisibleInLandscape)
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
            putBoolean(KEY_SHOW_ALBUM_ART, newSettings.showAlbumArt)
            putBoolean(KEY_SHOW_WAVEFORM, newSettings.showWaveform)
            putBoolean(KEY_FEAT_CALLS, newSettings.callsEnabled)
            putBoolean(KEY_HIDE_CALLER_DETAILS, newSettings.hideCallerDetails)
            putBoolean(KEY_FEAT_NOTIFS, newSettings.notificationsEnabled)
            putBoolean(KEY_PRIVACY_HIDE_NOTIF, newSettings.privacyHideNotifContent)
            putBoolean(KEY_FILTER_NOTIF_APPS, newSettings.filterNotificationApps)
            putStringSet(KEY_ALLOWED_NOTIF_PKGS, HashSet(newSettings.allowedNotificationPackages))
            putBoolean(KEY_FEAT_CHARGING, newSettings.chargingEnabled)
            putBoolean(KEY_SHOW_DISCONNECT_ALERT, newSettings.showDisconnectAlert)
            putBoolean(KEY_FEAT_TIMER, newSettings.timerEnabled)
            putBoolean(KEY_FEAT_VOLUME, newSettings.volumeEnabled)
            putBoolean(KEY_FEAT_BT, newSettings.bluetoothEnabled)
            putBoolean(KEY_FEAT_SYSTEM, newSettings.systemEventsEnabled)
            putBoolean(KEY_FEAT_LOCK, newSettings.lockScreenEnabled)
            putBoolean(KEY_FEAT_RECORDING, newSettings.screenRecordingEnabled)
            putBoolean(KEY_FEAT_PRIVACY_DOTS, newSettings.privacyIndicatorsEnabled)
            apply()
        }
        _settings.value = newSettings
    }

    companion object {
        private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
        private const val KEY_HIDE_IDLE_PILL = "hide_idle_pill"
        private const val KEY_KEEP_LANDSCAPE = "keep_visible_landscape"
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
        private const val KEY_SHOW_ALBUM_ART = "show_album_art"
        private const val KEY_SHOW_WAVEFORM = "show_waveform"
        private const val KEY_FEAT_CALLS = "feat_calls"
        private const val KEY_HIDE_CALLER_DETAILS = "hide_caller_details"
        private const val KEY_FEAT_NOTIFS = "feat_notifs"
        private const val KEY_PRIVACY_HIDE_NOTIF = "privacy_hide_notif"
        private const val KEY_FILTER_NOTIF_APPS = "filter_notif_apps"
        private const val KEY_ALLOWED_NOTIF_PKGS = "allowed_notif_pkgs"
        private const val KEY_FEAT_CHARGING = "feat_charging"
        private const val KEY_SHOW_DISCONNECT_ALERT = "show_disconnect_alert"
        private const val KEY_FEAT_TIMER = "feat_timer"
        private const val KEY_FEAT_VOLUME = "feat_volume"
        private const val KEY_FEAT_BT = "feat_bt"
        private const val KEY_FEAT_SYSTEM = "feat_system"
        private const val KEY_FEAT_LOCK = "feat_lock"
        private const val KEY_FEAT_RECORDING = "feat_recording"
        private const val KEY_FEAT_PRIVACY_DOTS = "feat_privacy_dots"

        @Volatile
        private var instance: IslandPreferences? = null

        fun getInstance(context: Context): IslandPreferences {
            return instance ?: synchronized(this) {
                instance ?: IslandPreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}

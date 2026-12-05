package com.example

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.model.CallStatus
import com.example.model.IslandEvent
import com.example.model.IslandMode
import com.example.receiver.SystemEventReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context verifies Dynamic Island app name`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Dynamic Island", appName)
    }

    @Test
    fun `preferences stores and updates calibration privacy and app filter`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = IslandPreferences.getInstance(context)

        val current = prefs.settings.value
        val updated = current.copy(
            yOffsetDp = 18,
            pillWidthDp = 128,
            hideIdlePill = true,
            privacyHideNotifContent = true,
            filterNotificationApps = true,
            allowedNotificationPackages = setOf("com.whatsapp", "com.spotify.music")
        )
        prefs.updateSettings(updated)

        val stored = prefs.settings.value
        assertEquals(18, stored.yOffsetDp)
        assertEquals(128, stored.pillWidthDp)
        assertTrue(stored.hideIdlePill)
        assertTrue(stored.privacyHideNotifContent)
        assertTrue(stored.filterNotificationApps)
        assertEquals(setOf("com.whatsapp", "com.spotify.music"), stored.allowedNotificationPackages)
    }

    @Test
    fun `state manager handles music, call priority, and deduplication`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = IslandPreferences.getInstance(context)
        prefs.updateSettings(prefs.settings.value.copy(musicEnabled = true, callsEnabled = true, notificationsEnabled = true))

        val stateManager = IslandStateManager.getInstance(context)
        stateManager.clearAllEvents()
        assertEquals(IslandMode.IDLE, stateManager.state.value.mode)

        // Post Music Event
        val musicEvent = IslandEvent.Music(
            id = "music",
            title = "Midnight City",
            artist = "M83",
            isPlaying = true,
            durationMs = 240_000L
        )
        stateManager.postEvent(musicEvent, autoExpand = true)
        assertEquals(IslandMode.EXPANDED, stateManager.state.value.mode)
        assertEquals("Midnight City", (stateManager.state.value.primaryEvent as IslandEvent.Music).title)

        // Higher-priority Incoming Call takes primary spot while Music becomes secondary
        val callEvent = IslandEvent.IncomingCall(
            callerName = "Alex",
            status = CallStatus.INCOMING
        )
        stateManager.postEvent(callEvent, autoExpand = true)
        assertTrue(stateManager.state.value.primaryEvent is IslandEvent.IncomingCall)
        assertTrue(stateManager.state.value.secondaryEvent is IslandEvent.Music)

        // Dismiss call -> returns to Split/Mini music
        stateManager.dismissEvent("call")
        assertTrue(stateManager.state.value.primaryEvent is IslandEvent.Music)
        assertNull(stateManager.state.value.secondaryEvent)
        assertEquals(IslandMode.MINI, stateManager.state.value.mode)

        // Deduplicated notification
        val notif1 = IslandEvent.Notification(
            id = "notif_1",
            notificationKey = "key_1",
            appName = "Messages",
            packageName = "com.google.android.apps.messaging",
            title = "Sam",
            text = "On my way"
        )
        stateManager.postNotificationIfUnique(notif1, autoCollapseMs = 4000L)
        assertEquals(IslandMode.EXPANDED, stateManager.state.value.mode)
        assertTrue(stateManager.state.value.primaryEvent is IslandEvent.Notification)

        stateManager.collapseIsland()
        assertEquals(IslandMode.SPLIT, stateManager.state.value.mode)

        // Posting identical notification within 4s does not re-expand
        stateManager.postNotificationIfUnique(notif1, autoCollapseMs = 4000L)
        assertEquals(IslandMode.SPLIT, stateManager.state.value.mode)

        stateManager.clearAllEvents()
        assertEquals(IslandMode.IDLE, stateManager.state.value.mode)
    }

    @Test
    fun `system event receiver debounces battery sticky broadcast and reacts to charging transition`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val stateManager = IslandStateManager.getInstance(context)
        stateManager.clearAllEvents()

        val receiver = SystemEventReceiver()

        // First broadcast records baseline (discharging 72%) without triggering popup
        val dischargingIntent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, 72)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_DISCHARGING)
            putExtra(BatteryManager.EXTRA_PLUGGED, 0)
        }
        receiver.onReceive(context, dischargingIntent)
        assertEquals(IslandMode.IDLE, stateManager.state.value.mode)

        // Plugged in transition triggers Charging Island
        val chargingIntent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, 72)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
            putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_AC)
        }
        receiver.onReceive(context, chargingIntent)
        assertEquals(IslandMode.EXPANDED, stateManager.state.value.mode)
        val chargingEvent = stateManager.state.value.primaryEvent as? IslandEvent.Charging
        assertNotNull(chargingEvent)
        assertEquals(72, chargingEvent?.batteryPct)
        assertTrue(chargingEvent?.isCharging == true)

        // Subsequent 73% tick does not re-expand after collapse
        stateManager.collapseIsland()
        assertEquals(IslandMode.MINI, stateManager.state.value.mode)

        val nextPctIntent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, 73)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
            putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_AC)
        }
        receiver.onReceive(context, nextPctIntent)
        assertEquals(IslandMode.MINI, stateManager.state.value.mode)

        stateManager.clearAllEvents()
    }

    @Test
    fun `music lifecycle preserves metadata on pause and returns to idle on stop`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = IslandPreferences.getInstance(context)
        prefs.updateSettings(prefs.settings.value.copy(musicEnabled = true))

        val stateManager = IslandStateManager.getInstance(context)
        stateManager.clearAllEvents()

        val initialElapsed = android.os.SystemClock.elapsedRealtime()
        val playing = IslandEvent.Music(
            id = "music",
            title = "Blinding Lights",
            artist = "The Weeknd",
            isPlaying = true,
            progressMs = 15_000L,
            durationMs = 200_000L,
            lastPositionUpdateMs = initialElapsed
        )
        stateManager.postEvent(playing, autoExpand = true)
        assertEquals(IslandMode.EXPANDED, stateManager.state.value.mode)
        assertTrue((stateManager.state.value.primaryEvent as IslandEvent.Music).isPlaying)

        // Collapse to mini mode while playing
        stateManager.collapseIsland()
        assertEquals(IslandMode.MINI, stateManager.state.value.mode)

        // Pause keeps music info visible with isPlaying = false
        val paused = playing.copy(isPlaying = false, progressMs = 20_000L)
        stateManager.postEvent(paused, autoExpand = false)
        assertEquals(IslandMode.MINI, stateManager.state.value.mode)
        val currentPaused = stateManager.state.value.primaryEvent as? IslandEvent.Music
        assertNotNull(currentPaused)
        assertEquals("Blinding Lights", currentPaused?.title)
        assertEquals("The Weeknd", currentPaused?.artist)
        assertEquals(false, currentPaused?.isPlaying)

        // Stop music -> dismisses back to IDLE
        stateManager.dismissEvent("music")
        assertEquals(IslandMode.IDLE, stateManager.state.value.mode)
        assertNull(stateManager.state.value.primaryEvent)
    }

    @Test
    fun `music event uses elapsedRealtime timebase instead of epoch wall clock`() {
        val elapsed = android.os.SystemClock.elapsedRealtime()
        val music = IslandEvent.Music(
            title = "Starboy",
            artist = "The Weeknd",
            isPlaying = true,
            progressMs = 10_000L,
            durationMs = 230_000L
        )
        assertTrue(
            "lastPositionUpdateMs should be close to SystemClock.elapsedRealtime()",
            kotlin.math.abs(music.lastPositionUpdateMs - elapsed) < 5_000L
        )
    }

    @Test
    fun `lock and unlock transitions update island lock state and broadcast receiver`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = IslandPreferences.getInstance(context)
        prefs.updateSettings(prefs.settings.value.copy(lockScreenEnabled = true))

        val stateManager = IslandStateManager.getInstance(context)
        stateManager.clearAllEvents()

        val receiver = SystemEventReceiver()
        receiver.onReceive(context, Intent(Intent.ACTION_SCREEN_OFF))
        assertTrue(stateManager.state.value.isDeviceLocked)
        val lockEvent = stateManager.state.value.primaryEvent as? IslandEvent.LockState
        assertNotNull(lockEvent)
        assertTrue(lockEvent?.isLocked == true)

        receiver.onReceive(context, Intent(Intent.ACTION_USER_PRESENT))
        assertEquals(false, stateManager.state.value.isDeviceLocked)
        val unlockEvent = stateManager.state.value.primaryEvent as? IslandEvent.LockState
        assertNotNull(unlockEvent)
        assertEquals(false, unlockEvent?.isLocked)
        assertTrue(unlockEvent?.justUnlocked == true)

        stateManager.clearAllEvents()
    }

    @Test
    fun `screen recording expands island with red indicator and transitions to completed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = IslandPreferences.getInstance(context)
        prefs.updateSettings(prefs.settings.value.copy(screenRecordingEnabled = true, privacyIndicatorsEnabled = true))

        val stateManager = IslandStateManager.getInstance(context)
        stateManager.clearAllEvents()

        stateManager.onScreenRecordingStarted(startTimeMs = System.currentTimeMillis() - 5000L)
        assertEquals(IslandMode.EXPANDED, stateManager.state.value.mode)
        assertTrue(stateManager.state.value.privacyIndicators.screenRecordingActive)
        val recEvent = stateManager.state.value.primaryEvent as? IslandEvent.ScreenRecording
        assertNotNull(recEvent)
        assertTrue(recEvent?.isRecording == true)

        stateManager.onScreenRecordingStopped(durationSeconds = 5)
        assertEquals(false, stateManager.state.value.privacyIndicators.screenRecordingActive)
        val doneEvent = stateManager.state.value.primaryEvent as? IslandEvent.ScreenRecording
        assertNotNull(doneEvent)
        assertTrue(doneEvent?.isCompleted == true)
        assertEquals(5, doneEvent?.durationSeconds)

        stateManager.clearAllEvents()
    }

    @Test
    fun `privacy indicators and rotation lock preferences persist cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = IslandPreferences.getInstance(context)
        val updated = prefs.settings.value.copy(
            keepVisibleInLandscape = true,
            lockScreenEnabled = false,
            screenRecordingEnabled = true,
            privacyIndicatorsEnabled = true
        )
        prefs.updateSettings(updated)

        val stored = prefs.settings.value
        assertTrue(stored.keepVisibleInLandscape)
        assertEquals(false, stored.lockScreenEnabled)
        assertTrue(stored.screenRecordingEnabled)
        assertTrue(stored.privacyIndicatorsEnabled)
    }
}

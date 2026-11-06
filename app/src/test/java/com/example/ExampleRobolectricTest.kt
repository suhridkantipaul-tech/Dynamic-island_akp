package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.model.IslandEvent
import com.example.model.IslandMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    fun `preferences stores and updates custom notch calibration`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = IslandPreferences.getInstance(context)

        val current = prefs.settings.value
        val updated = current.copy(
            yOffsetDp = 22,
            pillWidthDp = 130,
            animationSpeed = "Apple Smooth"
        )
        prefs.updateSettings(updated)

        val stored = prefs.settings.value
        assertEquals(22, stored.yOffsetDp)
        assertEquals(130, stored.pillWidthDp)
        assertEquals("Apple Smooth", stored.animationSpeed)
    }

    @Test
    fun `state manager handles music and charging events`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val stateManager = IslandStateManager.getInstance(context)

        // Clear initial state
        stateManager.clearAllEvents()
        assertEquals(IslandMode.IDLE, stateManager.state.value.mode)

        // Post Music Event
        val musicEvent = IslandEvent.Music(
            id = "music",
            title = "Starboy",
            artist = "The Weeknd",
            isPlaying = true
        )
        stateManager.postEvent(musicEvent, autoExpand = true)

        assertEquals(IslandMode.EXPANDED, stateManager.state.value.mode)
        assertNotNull(stateManager.state.value.primaryEvent)
        assertEquals("Starboy", (stateManager.state.value.primaryEvent as IslandEvent.Music).title)

        // Collapse
        stateManager.collapseIsland()
        assertEquals(IslandMode.MINI, stateManager.state.value.mode)

        // Dismiss
        stateManager.dismissEvent("music")
        assertEquals(IslandMode.IDLE, stateManager.state.value.mode)
    }
}

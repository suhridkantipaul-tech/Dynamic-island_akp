package com.example

import android.app.Application
import android.provider.Settings
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.service.DynamicIslandOverlayService

class DynamicIslandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = IslandPreferences.getInstance(this)
        val stateManager = IslandStateManager.getInstance(this)
        stateManager.startSystemIntegrations()

        if (prefs.settings.value.isOverlayEnabled && Settings.canDrawOverlays(this)) {
            DynamicIslandOverlayService.start(this)
        }
    }
}

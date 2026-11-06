package com.example

import android.app.Application
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.service.DynamicIslandOverlayService

class DynamicIslandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize preferences and state manager
        val prefs = IslandPreferences.getInstance(this)
        IslandStateManager.getInstance(this)

        // If overlay was previously enabled and permission is granted, start service
        if (prefs.settings.value.isOverlayEnabled && android.provider.Settings.canDrawOverlays(this)) {
            DynamicIslandOverlayService.start(this)
        }
    }
}

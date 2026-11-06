package com.example.receiver

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.model.ConnectionType
import com.example.model.IslandEvent
import com.example.model.RingerMode
import com.example.service.DynamicIslandOverlayService

class SystemEventReceiver(private val context: Context) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val manager = IslandStateManager.getInstance(context)

        when (action) {
            Intent.ACTION_BATTERY_CHANGED -> {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)

                val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 50
                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                val isFull = status == BatteryManager.BATTERY_STATUS_FULL || pct >= 100

                val chargeType = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "Fast Charging"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB Charging"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "MagSafe Wireless"
                    else -> "Battery"
                }

                // If plugged event, auto-expand charging island for 3.5 seconds
                if (isCharging) {
                    manager.postEvent(
                        IslandEvent.Charging(
                            batteryPct = pct,
                            isCharging = true,
                            chargeType = chargeType,
                            isFull = isFull
                        ),
                        autoExpand = true,
                        temporaryDurationMs = 4000L
                    )
                }
            }

            Intent.ACTION_POWER_CONNECTED -> {
                val batteryStatus: Intent? = context.registerReceiver(
                    null,
                    IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                )
                val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 80
                val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: 100
                val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 80

                manager.postEvent(
                    IslandEvent.Charging(
                        batteryPct = pct,
                        isCharging = true,
                        chargeType = "Fast Charging",
                        isFull = pct >= 100
                    ),
                    autoExpand = true,
                    temporaryDurationMs = 4500L
                )
            }

            Intent.ACTION_POWER_DISCONNECTED -> {
                manager.dismissEvent("charging")
            }

            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                @Suppress("DEPRECATION")
                val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                val name = try {
                    device?.name ?: "Bluetooth Device"
                } catch (_: SecurityException) {
                    "Bluetooth Device"
                }

                val type = if (name.contains("AirPods", ignoreCase = true)) {
                    ConnectionType.AIRPODS
                } else if (name.contains("Buds", ignoreCase = true) || name.contains("Headphone", ignoreCase = true) || name.contains("Ear", ignoreCase = true)) {
                    ConnectionType.BLUETOOTH_HEADPHONES
                } else {
                    ConnectionType.BLUETOOTH_DEVICE
                }

                manager.postEvent(
                    IslandEvent.Connectivity(
                        type = type,
                        deviceName = name,
                        statusText = "Connected",
                        batteryPct = 95
                    ),
                    autoExpand = true,
                    temporaryDurationMs = 4000L
                )
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                manager.dismissEvent("connectivity")
            }

            AudioManager.ACTION_HEADSET_PLUG -> {
                val state = intent.getIntExtra("state", -1)
                val name = intent.getStringExtra("name") ?: "Headphones"
                if (state == 1) { // Plugged
                    manager.postEvent(
                        IslandEvent.Connectivity(
                            type = ConnectionType.BLUETOOTH_HEADPHONES,
                            deviceName = name,
                            statusText = "Headphones Connected"
                        ),
                        autoExpand = true,
                        temporaryDurationMs = 3500L
                    )
                } else if (state == 0) {
                    manager.dismissEvent("connectivity")
                }
            }

            AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                val ringerMode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
                val mode = when (ringerMode) {
                    AudioManager.RINGER_MODE_SILENT -> RingerMode.SILENT
                    AudioManager.RINGER_MODE_VIBRATE -> RingerMode.VIBRATE
                    else -> RingerMode.RING
                }
                manager.postEvent(
                    IslandEvent.Ringer(mode = mode),
                    autoExpand = true,
                    temporaryDurationMs = 3000L
                )
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val settings = IslandPreferences.getInstance(context).settings.value
            if (settings.isOverlayEnabled) {
                DynamicIslandOverlayService.start(context)
            }
        }
    }
}

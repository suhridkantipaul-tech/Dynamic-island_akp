package com.example.receiver

import android.app.KeyguardManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.model.ConnectionType
import com.example.model.IslandEvent
import com.example.model.RingerMode
import com.example.service.DynamicIslandOverlayService

class SystemEventReceiver(
    private val onWindowSyncRequested: (() -> Unit)? = null
) : BroadcastReceiver() {

    private var lastIsCharging: Boolean? = null
    private var lastIsFull: Boolean? = null
    private var lastRingerMode: Int? = null

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val manager = IslandStateManager.getInstance(context)
        val settings = IslandPreferences.getInstance(context).settings.value

        when (action) {
            Intent.ACTION_SCREEN_OFF -> {
                manager.onDeviceLockStateChanged(locked = true)
                onWindowSyncRequested?.invoke()
            }

            Intent.ACTION_SCREEN_ON -> {
                val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                val locked = keyguard?.isKeyguardLocked == true
                manager.onDeviceLockStateChanged(locked = locked)
                onWindowSyncRequested?.invoke()
            }

            Intent.ACTION_USER_PRESENT -> {
                manager.onDeviceLockStateChanged(locked = false)
                onWindowSyncRequested?.invoke()
            }
            Intent.ACTION_BATTERY_CHANGED -> {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level < 0 || scale <= 0) return

                val pct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)

                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL ||
                    plugged != 0
                val isFull = status == BatteryManager.BATTERY_STATUS_FULL || pct >= 100

                val chargeType = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "Fast Charging"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB Charging"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless Charging"
                    else -> "Charging"
                }

                val prevCharging = lastIsCharging
                val prevFull = lastIsFull
                lastIsCharging = isCharging
                lastIsFull = isFull

                // First sticky broadcast on service startup: record baseline without interrupting user
                if (prevCharging == null) return

                if (isCharging && (!prevCharging || (isFull && prevFull == false))) {
                    manager.postEvent(
                        IslandEvent.Charging(
                            batteryPct = pct,
                            isCharging = true,
                            chargeType = chargeType,
                            isFull = isFull,
                            isDisconnected = false
                        ),
                        autoExpand = true,
                        temporaryDurationMs = 3800L
                    )
                } else if (!isCharging && prevCharging) {
                    if (settings.showDisconnectAlert) {
                        manager.postEvent(
                            IslandEvent.Charging(
                                batteryPct = pct,
                                isCharging = false,
                                chargeType = "Unplugged",
                                isFull = false,
                                isDisconnected = true
                            ),
                            autoExpand = true,
                            temporaryDurationMs = 2600L,
                            triggerHaptic = false
                        )
                    } else {
                        manager.dismissEvent("charging")
                    }
                }
            }

            Intent.ACTION_POWER_CONNECTED -> {
                val batteryStatus = context.registerReceiver(
                    null,
                    IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                ) ?: return
                val level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level < 0 || scale <= 0) return

                val pct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                val plugged = batteryStatus.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                val status = batteryStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val isFull = status == BatteryManager.BATTERY_STATUS_FULL || pct >= 100
                val chargeType = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "Fast Charging"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB Charging"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless Charging"
                    else -> "Charging"
                }

                lastIsCharging = true
                lastIsFull = isFull

                manager.postEvent(
                    IslandEvent.Charging(
                        batteryPct = pct,
                        isCharging = true,
                        chargeType = chargeType,
                        isFull = isFull
                    ),
                    autoExpand = true,
                    temporaryDurationMs = 3800L
                )
            }

            Intent.ACTION_POWER_DISCONNECTED -> {
                lastIsCharging = false
                lastIsFull = false
                if (settings.showDisconnectAlert) {
                    val batteryStatus = context.registerReceiver(
                        null,
                        IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                    )
                    val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                    val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                    val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 0
                    manager.postEvent(
                        IslandEvent.Charging(
                            batteryPct = pct,
                            isCharging = false,
                            chargeType = "Unplugged",
                            isFull = false,
                            isDisconnected = true
                        ),
                        autoExpand = true,
                        temporaryDurationMs = 2600L,
                        triggerHaptic = false
                    )
                } else {
                    manager.dismissEvent("charging")
                }
            }

            VOLUME_CHANGED_ACTION -> {
                val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
                val newVolume = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
                val prevVolume = intent.getIntExtra(EXTRA_PREV_VOLUME_STREAM_VALUE, -1)

                if (newVolume < 0 || newVolume == prevVolume) return
                if (streamType != AudioManager.STREAM_MUSIC &&
                    streamType != AudioManager.STREAM_RING &&
                    streamType != AudioManager.STREAM_VOICE_CALL
                ) {
                    return
                }

                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
                val maxVolume = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
                val streamLabel = when (streamType) {
                    AudioManager.STREAM_MUSIC -> "Media"
                    AudioManager.STREAM_RING -> "Ringtone"
                    AudioManager.STREAM_VOICE_CALL -> "Call"
                    else -> "Volume"
                }

                manager.postEvent(
                    IslandEvent.Volume(
                        volumeLevel = newVolume.coerceIn(0, maxVolume),
                        maxVolume = maxVolume,
                        streamType = streamLabel,
                        isMuted = newVolume == 0
                    ),
                    autoExpand = true,
                    temporaryDurationMs = 2200L,
                    triggerHaptic = false
                )
            }

            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }

                val name = try {
                    device?.name?.takeIf { it.isNotBlank() } ?: "Bluetooth Device"
                } catch (_: SecurityException) {
                    "Bluetooth Device"
                }

                val batteryExtra = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                val realBattery = if (batteryExtra in 0..100) batteryExtra else null

                val isAudio = name.contains("Buds", ignoreCase = true) ||
                    name.contains("Pods", ignoreCase = true) ||
                    name.contains("Headphone", ignoreCase = true) ||
                    name.contains("Ear", ignoreCase = true) ||
                    name.contains("Audio", ignoreCase = true)

                manager.postEvent(
                    IslandEvent.Connectivity(
                        type = if (isAudio) ConnectionType.AUDIO_ACCESSORY else ConnectionType.BLUETOOTH_DEVICE,
                        deviceName = name,
                        statusText = "Connected",
                        batteryPct = realBattery
                    ),
                    autoExpand = true,
                    temporaryDurationMs = 3500L
                )
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                manager.dismissEvent("connectivity")
            }

            AudioManager.ACTION_HEADSET_PLUG -> {
                val state = intent.getIntExtra("state", -1)
                val name = intent.getStringExtra("name")?.takeIf { it.isNotBlank() } ?: "Headphones"
                if (state == 1) {
                    manager.postEvent(
                        IslandEvent.Connectivity(
                            type = ConnectionType.AUDIO_ACCESSORY,
                            deviceName = name,
                            statusText = "Audio Connected"
                        ),
                        autoExpand = true,
                        temporaryDurationMs = 3000L
                    )
                } else if (state == 0) {
                    manager.dismissEvent("connectivity")
                }
            }

            AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                val ringerMode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
                if (lastRingerMode == null) {
                    lastRingerMode = ringerMode
                    return
                }
                if (ringerMode == lastRingerMode) return
                lastRingerMode = ringerMode

                val mode = when (ringerMode) {
                    AudioManager.RINGER_MODE_SILENT -> RingerMode.SILENT
                    AudioManager.RINGER_MODE_VIBRATE -> RingerMode.VIBRATE
                    else -> RingerMode.RING
                }
                manager.postEvent(
                    IslandEvent.Ringer(mode = mode),
                    autoExpand = true,
                    temporaryDurationMs = 2600L
                )
            }
        }
    }

    companion object {
        const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
        const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
        const val EXTRA_PREV_VOLUME_STREAM_VALUE = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val settings = IslandPreferences.getInstance(context).settings.value
            if (settings.isOverlayEnabled && android.provider.Settings.canDrawOverlays(context)) {
                DynamicIslandOverlayService.start(context)
            }
        }
    }
}

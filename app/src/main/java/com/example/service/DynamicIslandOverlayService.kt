package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.model.IslandMode
import com.example.receiver.SystemEventReceiver
import com.example.ui.components.DynamicIslandHost
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class DynamicIslandOverlayService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private lateinit var windowManager: WindowManager
    private var composeView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val appViewModelStore = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = appViewModelStore
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private var systemReceiver: SystemEventReceiver? = null
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildForegroundNotification())

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        initOverlayView()
        registerSystemReceivers()
        observeStateForWindowResize()
    }

    private fun initOverlayView() {
        if (!Settings.canDrawOverlays(this)) return

        val preferences = IslandPreferences.getInstance(this)
        val density = resources.displayMetrics.density

        val initialSettings = preferences.settings.value
        val initialWidthPx = ((initialSettings.pillWidthDp + 40) * density).toInt()
        val initialHeightPx = ((initialSettings.pillHeightDp + 40) * density).toInt()
        val yOffsetPx = (initialSettings.yOffsetDp * density).toInt()
        val xOffsetPx = (initialSettings.xOffsetDp * density).toInt()

        val params = WindowManager.LayoutParams(
            initialWidthPx,
            initialHeightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = when (initialSettings.notchPosition) {
                "Left" -> Gravity.TOP or Gravity.START
                "Right" -> Gravity.TOP or Gravity.END
                else -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            }
            x = xOffsetPx
            y = yOffsetPx
        }
        layoutParams = params

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@DynamicIslandOverlayService)
            setViewTreeViewModelStoreOwner(this@DynamicIslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@DynamicIslandOverlayService)

            setContent {
                MyApplicationTheme {
                    val islandState by IslandStateManager.getInstance(applicationContext).state.collectAsState()
                    val settings by preferences.settings.collectAsState()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 4.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        DynamicIslandHost(
                            state = islandState,
                            settings = settings,
                            isInteractiveInOverlay = true,
                            onExpand = {
                                IslandStateManager.getInstance(applicationContext).expandIsland()
                            },
                            onCollapse = {
                                IslandStateManager.getInstance(applicationContext).collapseIsland()
                            },
                            onDismiss = {
                                IslandStateManager.getInstance(applicationContext).dismissCurrentOrEvent()
                            }
                        )
                    }
                }
            }
        }

        composeView = view
        try {
            windowManager.addView(view, params)
        } catch (_: Exception) {
            // Window already added or permission denied
        }
    }

    private fun observeStateForWindowResize() {
        val preferences = IslandPreferences.getInstance(this)
        val stateManager = IslandStateManager.getInstance(this)

        scope.launch {
            combine(stateManager.state, preferences.settings) { state, settings ->
                state to settings
            }.collect { (state, settings) ->
                val params = layoutParams ?: return@collect
                val view = composeView ?: return@collect
                val density = resources.displayMetrics.density

                val isExpanded = state.mode == IslandMode.EXPANDED
                val isSplit = state.mode == IslandMode.SPLIT

                val widthDp = when {
                    isExpanded -> settings.expandedWidthDp + 30
                    isSplit -> settings.pillWidthDp + 90
                    else -> settings.pillWidthDp + 40
                }

                val heightDp = when {
                    isExpanded -> 230
                    else -> settings.pillHeightDp + 30
                }

                params.width = (widthDp * density).toInt()
                params.height = (heightDp * density).toInt()
                params.x = (settings.xOffsetDp * density).toInt()
                params.y = (settings.yOffsetDp * density).toInt()
                params.gravity = when (settings.notchPosition) {
                    "Left" -> Gravity.TOP or Gravity.START
                    "Right" -> Gravity.TOP or Gravity.END
                    else -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
                }

                try {
                    windowManager.updateViewLayout(view, params)
                } catch (_: Exception) {
                    // Ignore layout update race conditions
                }
            }
        }
    }

    private fun registerSystemReceivers() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        val receiver = SystemEventReceiver(this)
        systemReceiver = receiver
        registerReceiver(receiver, filter)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Dynamic Island Overlay Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the Dynamic Island overlay active on screen"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Dynamic Island Active")
            .setContentText("iPhone 17 Pro Max Dynamic Island running")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        appViewModelStore.clear()

        systemReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {}
        }

        composeView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
            composeView = null
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "dynamic_island_overlay_channel"
        const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, DynamicIslandOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, DynamicIslandOverlayService::class.java)
            context.stopService(intent)
        }
    }
}

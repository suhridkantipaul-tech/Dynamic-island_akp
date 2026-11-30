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
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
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
import com.example.model.ConnectionType
import com.example.model.IslandEvent
import com.example.model.IslandMode
import com.example.model.IslandSettings
import com.example.model.IslandState
import com.example.receiver.SystemEventReceiver
import com.example.ui.components.DynamicIslandHost
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
    private var connectivityManager: ConnectivityManager? = null
    private var wifiCallback: ConnectivityManager.NetworkCallback? = null
    private var isFirstWifiCallback = true

    private val serviceJob = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Main.immediate + serviceJob)

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildForegroundNotification())

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        initOverlayView()
        registerSystemReceivers()
        registerWifiCallback()
        IslandStateManager.getInstance(applicationContext).startSystemIntegrations()
        observeStateForWindowResize()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (composeView == null) {
            initOverlayView()
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val state = IslandStateManager.getInstance(applicationContext).state.value
        val settings = IslandPreferences.getInstance(applicationContext).settings.value
        updateWindowLayout(state, settings, newConfig.orientation)
    }

    private fun initOverlayView() {
        if (!Settings.canDrawOverlays(this) || composeView != null) return

        val preferences = IslandPreferences.getInstance(this)
        val initialSettings = preferences.settings.value
        val initialState = IslandStateManager.getInstance(applicationContext).state.value

        val params = WindowManager.LayoutParams(
            1,
            1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        )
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
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        DynamicIslandHost(
                            state = islandState,
                            settings = settings,
                            isOverlayMode = true,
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
        updateWindowLayout(initialState, initialSettings, resources.configuration.orientation)
        try {
            windowManager.addView(view, params)
        } catch (_: Exception) {
            composeView = null
        }
    }

    private fun observeStateForWindowResize() {
        val preferences = IslandPreferences.getInstance(this)
        val stateManager = IslandStateManager.getInstance(this)

        scope.launch {
            combine(stateManager.state, preferences.settings) { state, settings ->
                state to settings
            }.collect { (state, settings) ->
                updateWindowLayout(state, settings, resources.configuration.orientation)
            }
        }
    }

    private data class WindowLayoutSignature(
        val visibility: Int,
        val flags: Int,
        val width: Int,
        val height: Int,
        val x: Int,
        val y: Int,
        val gravity: Int
    )

    private var lastAppliedLayoutSignature: WindowLayoutSignature? = null

    private fun updateWindowLayout(
        state: IslandState,
        settings: IslandSettings,
        orientation: Int
    ) {
        val params = layoutParams ?: return
        val view = composeView ?: return
        val density = resources.displayMetrics.density

        val isIdleHidden = state.mode == IslandMode.IDLE &&
            (settings.hideIdlePill || orientation == Configuration.ORIENTATION_LANDSCAPE)

        val targetVisibility: Int
        val targetFlags: Int
        val targetWidth: Int
        val targetHeight: Int

        if (isIdleHidden) {
            targetVisibility = View.GONE
            targetFlags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            targetWidth = 1
            targetHeight = 1
        } else {
            targetVisibility = View.VISIBLE
            targetFlags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()

            val isExpanded = state.mode == IslandMode.EXPANDED
            val isSplit = state.mode == IslandMode.SPLIT

            val widthDp = when {
                isExpanded -> settings.expandedWidthDp + 16
                isSplit -> settings.pillWidthDp + 110
                state.mode == IslandMode.MINI -> settings.pillWidthDp + 84
                else -> settings.pillWidthDp + 8
            }

            val heightDp = when {
                isExpanded -> 220
                else -> settings.pillHeightDp + 12
            }

            targetWidth = (widthDp * density).toInt()
            targetHeight = (heightDp * density).toInt()
        }

        val targetX = (settings.xOffsetDp * density).toInt()
        val targetY = (settings.yOffsetDp * density).toInt()
        val targetGravity = when (settings.notchPosition) {
            "Left" -> Gravity.TOP or Gravity.START
            "Right" -> Gravity.TOP or Gravity.END
            else -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }

        val signature = WindowLayoutSignature(
            visibility = targetVisibility,
            flags = targetFlags,
            width = targetWidth,
            height = targetHeight,
            x = targetX,
            y = targetY,
            gravity = targetGravity
        )

        if (signature == lastAppliedLayoutSignature && view.isAttachedToWindow) {
            return
        }

        view.visibility = targetVisibility
        params.flags = targetFlags
        params.width = targetWidth
        params.height = targetHeight
        params.x = targetX
        params.y = targetY
        params.gravity = targetGravity
        lastAppliedLayoutSignature = signature

        if (view.isAttachedToWindow) {
            try {
                windowManager.updateViewLayout(view, params)
            } catch (_: Exception) {
            }
        }
    }

    private fun registerSystemReceivers() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(SystemEventReceiver.VOLUME_CHANGED_ACTION)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        val receiver = SystemEventReceiver()
        systemReceiver = receiver
        ContextCompat.registerReceiver(
            this,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    private fun registerWifiCallback() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (isFirstWifiCallback) {
                    isFirstWifiCallback = false
                    return
                }
                val settings = IslandPreferences.getInstance(applicationContext).settings.value
                if (!settings.bluetoothEnabled) return
                IslandStateManager.getInstance(applicationContext).postEvent(
                    IslandEvent.Connectivity(
                        type = ConnectionType.WIFI,
                        deviceName = "Wi-Fi",
                        statusText = "Connected"
                    ),
                    autoExpand = false,
                    temporaryDurationMs = 2800L,
                    triggerHaptic = false
                )
            }
        }
        wifiCallback = callback
        try {
            cm.registerNetworkCallback(request, callback)
        } catch (_: Exception) {
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Dynamic Island Overlay Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the Dynamic Island floating overlay active"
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
            .setContentText("Tap to customize position and modules")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        serviceJob.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        appViewModelStore.clear()

        systemReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {
            }
        }
        systemReceiver = null

        wifiCallback?.let { cb ->
            try {
                connectivityManager?.unregisterNetworkCallback(cb)
            } catch (_: Exception) {
            }
        }
        wifiCallback = null

        composeView?.let {
            try {
                if (it.isAttachedToWindow) {
                    windowManager.removeViewImmediate(it)
                }
            } catch (_: Exception) {
            }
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

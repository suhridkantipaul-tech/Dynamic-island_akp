package com.example.manager

import android.content.Context
import com.example.data.IslandPreferences
import com.example.model.ConnectionType
import com.example.model.IslandEvent
import com.example.model.IslandMode
import com.example.model.IslandState
import com.example.model.RingerMode
import com.example.util.HapticHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class IslandStateManager private constructor(private val appContext: Context) {
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private val preferences = IslandPreferences.getInstance(appContext)

    private val _state = MutableStateFlow(IslandState(mode = IslandMode.IDLE))
    val state: StateFlow<IslandState> = _state.asStateFlow()

    private val activeEvents = mutableMapOf<String, IslandEvent>()
    private var autoCollapseJob: Job? = null
    private var temporaryDismissJob: Job? = null
    private var timerTickerJob: Job? = null

    init {
        // Observe settings changes if needed
    }

    fun postEvent(
        event: IslandEvent,
        autoExpand: Boolean = false,
        temporaryDurationMs: Long? = null
    ) {
        val settings = preferences.settings.value
        if (!isFeatureEnabled(event, settings)) return

        if (settings.hapticEnabled) {
            HapticHelper.performHaptic(appContext, settings.hapticStrength)
        }

        activeEvents[event.id] = event
        temporaryDismissJob?.cancel()

        // Determine layout mode
        val primary = getTopPriorityEvent()
        val secondary = getSecondaryEvent(primary)

        val targetMode = if (autoExpand) {
            IslandMode.EXPANDED
        } else if (secondary != null) {
            IslandMode.SPLIT
        } else if (primary != null) {
            IslandMode.MINI
        } else {
            IslandMode.IDLE
        }

        _state.value = IslandState(
            mode = targetMode,
            primaryEvent = primary,
            secondaryEvent = secondary,
            lastUpdated = System.currentTimeMillis()
        )

        if (autoExpand) {
            scheduleAutoCollapse(settings.autoCollapseSeconds * 1000L)
        }

        if (temporaryDurationMs != null) {
            temporaryDismissJob = scope.launch {
                delay(temporaryDurationMs)
                dismissEvent(event.id)
            }
        }

        // Handle live ticking if event is timer or stopwatch
        if (event is IslandEvent.Timer && event.isRunning) {
            startTimerTicker()
        }
    }

    fun expandIsland() {
        val currentState = _state.value
        val primary = currentState.primaryEvent ?: return
        val settings = preferences.settings.value

        if (settings.hapticEnabled) {
            HapticHelper.performHaptic(appContext, settings.hapticStrength)
        }

        _state.value = currentState.copy(mode = IslandMode.EXPANDED)
        scheduleAutoCollapse(settings.autoCollapseSeconds * 1000L)
    }

    fun collapseIsland() {
        autoCollapseJob?.cancel()
        val currentState = _state.value
        val primary = currentState.primaryEvent
        val secondary = currentState.secondaryEvent

        val targetMode = if (secondary != null && primary != null) {
            IslandMode.SPLIT
        } else if (primary != null) {
            IslandMode.MINI
        } else {
            IslandMode.IDLE
        }

        _state.value = currentState.copy(mode = targetMode)
    }

    fun dismissCurrentOrEvent(eventId: String? = null) {
        val idToDismiss = eventId ?: _state.value.primaryEvent?.id
        if (idToDismiss != null) {
            dismissEvent(idToDismiss)
        } else {
            collapseIsland()
        }
    }

    fun dismissEvent(id: String) {
        activeEvents.remove(id)
        if (id == "timer") {
            timerTickerJob?.cancel()
        }

        val primary = getTopPriorityEvent()
        val secondary = getSecondaryEvent(primary)

        val targetMode = if (secondary != null && primary != null) {
            IslandMode.SPLIT
        } else if (primary != null) {
            IslandMode.MINI
        } else {
            IslandMode.IDLE
        }

        _state.value = IslandState(
            mode = targetMode,
            primaryEvent = primary,
            secondaryEvent = secondary,
            lastUpdated = System.currentTimeMillis()
        )
    }

    fun clearAllEvents() {
        activeEvents.clear()
        timerTickerJob?.cancel()
        autoCollapseJob?.cancel()
        temporaryDismissJob?.cancel()
        _state.value = IslandState(mode = IslandMode.IDLE)
    }

    // --- Interactive Action Callbacks ---

    fun togglePlayPause() {
        val current = activeEvents["music"] as? IslandEvent.Music ?: return
        val updated = current.copy(isPlaying = !current.isPlaying)
        postEvent(updated, autoExpand = false)
    }

    fun nextTrack() {
        val current = activeEvents["music"] as? IslandEvent.Music ?: return
        val updated = current.copy(
            title = "Starboy (Remix)",
            artist = "The Weeknd ft. Daft Punk",
            progressMs = 0L,
            isPlaying = true
        )
        postEvent(updated, autoExpand = false)
    }

    fun prevTrack() {
        val current = activeEvents["music"] as? IslandEvent.Music ?: return
        val updated = current.copy(
            title = "Blinding Lights",
            artist = "The Weeknd",
            progressMs = 0L,
            isPlaying = true
        )
        postEvent(updated, autoExpand = false)
    }

    fun answerCall() {
        val current = activeEvents["call"] as? IslandEvent.IncomingCall ?: return
        val updated = current.copy(isAnswered = true)
        postEvent(updated, autoExpand = false)
    }

    fun declineCall() {
        dismissEvent("call")
    }

    fun toggleTimer() {
        val current = activeEvents["timer"] as? IslandEvent.Timer ?: return
        val updated = current.copy(isRunning = !current.isRunning)
        postEvent(updated, autoExpand = false)
        if (updated.isRunning) {
            startTimerTicker()
        } else {
            timerTickerJob?.cancel()
        }
    }

    fun resetTimer() {
        dismissEvent("timer")
    }

    private fun startTimerTicker() {
        timerTickerJob?.cancel()
        timerTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = activeEvents["timer"] as? IslandEvent.Timer ?: break
                if (!current.isRunning) break

                if (current.remainingSeconds > 0) {
                    val nextSec = current.remainingSeconds - 1
                    val updated = current.copy(remainingSeconds = nextSec)
                    activeEvents["timer"] = updated
                    if (_state.value.primaryEvent?.id == "timer") {
                        _state.value = _state.value.copy(primaryEvent = updated)
                    } else if (_state.value.secondaryEvent?.id == "timer") {
                        _state.value = _state.value.copy(secondaryEvent = updated)
                    }
                } else {
                    // Timer finished
                    dismissEvent("timer")
                    break
                }
            }
        }
    }

    private fun scheduleAutoCollapse(delayMs: Long) {
        autoCollapseJob?.cancel()
        autoCollapseJob = scope.launch {
            delay(delayMs)
            collapseIsland()
        }
    }

    private fun getTopPriorityEvent(): IslandEvent? {
        return activeEvents.values.maxByOrNull { it.priority }
    }

    private fun getSecondaryEvent(primary: IslandEvent?): IslandEvent? {
        if (primary == null) return null
        return activeEvents.values
            .filter { it.id != primary.id }
            .maxByOrNull { it.priority }
    }

    private fun isFeatureEnabled(event: IslandEvent, settings: com.example.model.IslandSettings): Boolean {
        return when (event) {
            is IslandEvent.Music -> settings.musicEnabled
            is IslandEvent.Charging -> settings.chargingEnabled
            is IslandEvent.Notification -> settings.notificationsEnabled
            is IslandEvent.IncomingCall -> settings.callsEnabled
            is IslandEvent.Timer, is IslandEvent.Stopwatch -> settings.timerEnabled
            is IslandEvent.Volume -> settings.volumeEnabled
            is IslandEvent.Connectivity -> settings.bluetoothEnabled
            is IslandEvent.Ringer, is IslandEvent.Flashlight, is IslandEvent.Navigation -> settings.systemEventsEnabled
        }
    }

    companion object {
        @Volatile
        private var instance: IslandStateManager? = null

        fun getInstance(context: Context): IslandStateManager {
            return instance ?: synchronized(this) {
                instance ?: IslandStateManager(context.applicationContext).also { instance = it }
            }
        }
    }
}

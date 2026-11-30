package com.example.manager

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.media.session.MediaSession
import android.os.SystemClock
import com.example.data.IslandPreferences
import com.example.model.CallStatus
import com.example.model.IslandEvent
import com.example.model.IslandMode
import com.example.model.IslandSettings
import com.example.model.IslandState
import com.example.util.HapticHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class IslandStateManager private constructor(private val appContext: Context) {
    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val preferences = IslandPreferences.getInstance(appContext)

    private val _state = MutableStateFlow(IslandState(mode = IslandMode.IDLE))
    val state: StateFlow<IslandState> = _state.asStateFlow()

    private val activeEvents = mutableMapOf<String, IslandEvent>()
    private val temporaryDismissJobs = mutableMapOf<String, Job>()
    private var autoCollapseJob: Job? = null
    private var timerTickerJob: Job? = null
    private var callTickerJob: Job? = null
    private var musicTickerJob: Job? = null

    // Notification deduplication cache: key -> (contentHash, timestampMs)
    private val recentNotifications = mutableMapOf<String, Pair<Int, Long>>()

    init {
        scope.launch {
            var lastMusicEnabled = preferences.settings.value.musicEnabled
            preferences.settings.collect { settings ->
                if (lastMusicEnabled != settings.musicEnabled) {
                    lastMusicEnabled = settings.musicEnabled
                    if (!settings.musicEnabled) {
                        dismissEvent("music")
                    } else {
                        mediaRepository.startObserving()
                    }
                }
            }
        }
    }

    val mediaRepository: MediaSessionRepository by lazy {
        MediaSessionRepository(appContext) { musicEvent ->
            if (musicEvent == null) {
                dismissEvent("music")
            } else if (preferences.settings.value.musicEnabled) {
                val previousMusic = activeEvents["music"] as? IslandEvent.Music
                val trackChanged = previousMusic != null && (
                    previousMusic.title != musicEvent.title ||
                        previousMusic.artist != musicEvent.artist
                    )
                val playbackStarted = (previousMusic == null || !previousMusic.isPlaying) && musicEvent.isPlaying
                val shouldExpand = playbackStarted || (trackChanged && musicEvent.isPlaying)
                postEvent(
                    event = musicEvent,
                    autoExpand = shouldExpand,
                    triggerHaptic = shouldExpand
                )
            }
        }
    }

    val callMonitor: CallMonitor by lazy {
        CallMonitor(
            context = appContext,
            onCallUpdated = { callEvent, autoExpand ->
                if (callEvent == null) {
                    dismissEvent("call")
                } else if (preferences.settings.value.callsEnabled) {
                    postEvent(
                        event = callEvent,
                        autoExpand = autoExpand,
                        triggerHaptic = autoExpand
                    )
                }
            },
            onCallEnded = { endStatus, durationSeconds ->
                if (preferences.settings.value.callsEnabled) {
                    val existing = activeEvents["call"] as? IslandEvent.IncomingCall
                    val endedEvent = (existing ?: IslandEvent.IncomingCall(
                        callerName = if (preferences.settings.value.hideCallerDetails) "Phone Call" else "Call",
                        status = endStatus
                    )).copy(
                        status = endStatus,
                        durationSeconds = durationSeconds,
                        canAnswerDirectly = false,
                        canDeclineDirectly = false
                    )
                    postEvent(
                        event = endedEvent,
                        autoExpand = false,
                        temporaryDurationMs = 2500L,
                        triggerHaptic = false
                    )
                }
            }
        )
    }

    fun startSystemIntegrations() {
        mediaRepository.startObserving()
        callMonitor.startMonitoring()
    }

    fun stopSystemIntegrations() {
        mediaRepository.stopObserving()
        callMonitor.stopMonitoring()
    }

    fun onMediaNotificationToken(
        token: MediaSession.Token,
        packageName: String? = null,
        fallbackTitle: String? = null,
        fallbackArtist: String? = null,
        fallbackArt: Bitmap? = null
    ) {
        if (preferences.settings.value.musicEnabled) {
            mediaRepository.attachFromToken(
                token = token,
                packageName = packageName,
                fallbackTitle = fallbackTitle,
                fallbackArtist = fallbackArtist,
                fallbackArt = fallbackArt
            )
        }
    }

    fun onMediaNotificationRemoved(token: MediaSession.Token?, packageName: String) {
        mediaRepository.onMediaNotificationRemoved(token, packageName)
    }

    fun postNotificationIfUnique(
        event: IslandEvent.Notification,
        autoCollapseMs: Long
    ) {
        val now = System.currentTimeMillis()
        val contentHash = (event.title + "|" + event.text).hashCode()
        val previous = recentNotifications[event.notificationKey]

        // Deduplicate identical notifications within 4 seconds
        if (previous != null && previous.first == contentHash && (now - previous.second) < 4000L) {
            return
        }

        // Cleanup stale entries
        if (recentNotifications.size > 40) {
            recentNotifications.entries.removeIf { now - it.value.second > 30_000L }
        }
        recentNotifications[event.notificationKey] = contentHash to now

        postEvent(
            event = event,
            autoExpand = true,
            temporaryDurationMs = autoCollapseMs
        )
    }

    fun postEvent(
        event: IslandEvent,
        autoExpand: Boolean = false,
        temporaryDurationMs: Long? = null,
        triggerHaptic: Boolean = true
    ) {
        val settings = preferences.settings.value
        if (!isFeatureEnabled(event, settings)) return

        if (triggerHaptic && settings.hapticEnabled) {
            HapticHelper.performHaptic(appContext, settings.hapticStrength)
        }

        activeEvents[event.id] = event
        temporaryDismissJobs.remove(event.id)?.cancel()

        val primary = getTopPriorityEvent()
        val secondary = getSecondaryEvent(primary)

        val shouldExpand = autoExpand && primary?.id == event.id
        val targetMode = when {
            shouldExpand -> IslandMode.EXPANDED
            _state.value.mode == IslandMode.EXPANDED && primary?.id == _state.value.primaryEvent?.id -> IslandMode.EXPANDED
            secondary != null -> IslandMode.SPLIT
            primary != null -> IslandMode.MINI
            else -> IslandMode.IDLE
        }

        _state.value = IslandState(
            mode = targetMode,
            primaryEvent = primary,
            secondaryEvent = secondary,
            lastUpdated = System.currentTimeMillis()
        )

        if (shouldExpand && event !is IslandEvent.IncomingCall) {
            scheduleAutoCollapse(settings.autoCollapseSeconds * 1000L)
        }

        if (temporaryDurationMs != null) {
            temporaryDismissJobs[event.id] = scope.launch {
                delay(temporaryDurationMs)
                dismissEvent(event.id)
            }
        }

        updateTickers()
    }

    fun expandIsland() {
        val currentState = _state.value
        if (currentState.primaryEvent == null) return
        val settings = preferences.settings.value

        if (settings.hapticEnabled) {
            HapticHelper.performHaptic(appContext, settings.hapticStrength)
        }

        _state.value = currentState.copy(mode = IslandMode.EXPANDED)

        // Keep incoming call expanded until answered/dismissed
        if (currentState.primaryEvent !is IslandEvent.IncomingCall ||
            currentState.primaryEvent.status != CallStatus.INCOMING
        ) {
            scheduleAutoCollapse(settings.autoCollapseSeconds * 1000L)
        }
        updateTickers()
    }

    fun collapseIsland() {
        autoCollapseJob?.cancel()
        val currentState = _state.value
        val primary = currentState.primaryEvent
        val secondary = currentState.secondaryEvent

        val targetMode = when {
            secondary != null && primary != null -> IslandMode.SPLIT
            primary != null -> IslandMode.MINI
            else -> IslandMode.IDLE
        }

        _state.value = currentState.copy(mode = targetMode)
        updateTickers()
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
        temporaryDismissJobs.remove(id)?.cancel()

        val primary = getTopPriorityEvent()
        val secondary = getSecondaryEvent(primary)

        val targetMode = when {
            secondary != null && primary != null -> IslandMode.SPLIT
            primary != null -> IslandMode.MINI
            else -> IslandMode.IDLE
        }

        _state.value = IslandState(
            mode = targetMode,
            primaryEvent = primary,
            secondaryEvent = secondary,
            lastUpdated = System.currentTimeMillis()
        )
        updateTickers()
    }

    fun clearAllEvents() {
        activeEvents.clear()
        temporaryDismissJobs.values.forEach { it.cancel() }
        temporaryDismissJobs.clear()
        timerTickerJob?.cancel()
        callTickerJob?.cancel()
        musicTickerJob?.cancel()
        autoCollapseJob?.cancel()
        _state.value = IslandState(mode = IslandMode.IDLE)
    }

    // --- Real Interactive Action Callbacks ---

    fun togglePlayPause() {
        if (preferences.settings.value.hapticEnabled) {
            HapticHelper.performHaptic(appContext, "Light")
        }
        mediaRepository.togglePlayPause()
        scheduleAutoCollapse(preferences.settings.value.autoCollapseSeconds * 1000L)
    }

    fun nextTrack() {
        if (preferences.settings.value.hapticEnabled) {
            HapticHelper.performHaptic(appContext, "Light")
        }
        mediaRepository.skipToNext()
        scheduleAutoCollapse(preferences.settings.value.autoCollapseSeconds * 1000L)
    }

    fun prevTrack() {
        if (preferences.settings.value.hapticEnabled) {
            HapticHelper.performHaptic(appContext, "Light")
        }
        mediaRepository.skipToPrevious()
        scheduleAutoCollapse(preferences.settings.value.autoCollapseSeconds * 1000L)
    }

    fun seekTo(positionMs: Long) {
        mediaRepository.seekTo(positionMs)
        scheduleAutoCollapse(preferences.settings.value.autoCollapseSeconds * 1000L)
    }

    fun openMediaApp() {
        if (mediaRepository.openMediaApp()) {
            collapseIsland()
        }
    }

    fun answerCall() {
        if (preferences.settings.value.hapticEnabled) {
            HapticHelper.performHaptic(appContext, "Medium")
        }
        callMonitor.answerCall()
        collapseIsland()
    }

    fun declineCall() {
        if (preferences.settings.value.hapticEnabled) {
            HapticHelper.performHaptic(appContext, "Medium")
        }
        callMonitor.declineCall()
    }

    fun openCallScreen() {
        if (callMonitor.openCallScreen()) {
            collapseIsland()
        }
    }

    fun openNotification(intent: PendingIntent?, notificationId: String) {
        try {
            intent?.send()
        } catch (_: Exception) {
        }
        dismissEvent(notificationId)
    }

    fun startLocalTimer(seconds: Int, label: String = "Timer") {
        postEvent(
            IslandEvent.Timer(
                remainingSeconds = seconds.coerceAtLeast(1),
                totalSeconds = seconds.coerceAtLeast(1),
                isRunning = true,
                label = label
            ),
            autoExpand = false
        )
    }

    fun toggleTimer() {
        val current = activeEvents["timer"] as? IslandEvent.Timer ?: return
        val updated = current.copy(isRunning = !current.isRunning)
        postEvent(updated, autoExpand = false, triggerHaptic = true)
    }

    fun resetTimer() {
        dismissEvent("timer")
    }

    private fun updateTickers() {
        // 1. Timer ticker
        val timer = activeEvents["timer"] as? IslandEvent.Timer
        if (timer != null && timer.isRunning) {
            if (timerTickerJob?.isActive != true) {
                startTimerTicker()
            }
        } else {
            timerTickerJob?.cancel()
            timerTickerJob = null
        }

        // 2. Call duration ticker
        val call = activeEvents["call"] as? IslandEvent.IncomingCall
        if (call != null && call.status == CallStatus.ACTIVE && call.startTimeMs > 0L) {
            if (callTickerJob?.isActive != true) {
                startCallTicker()
            }
        } else {
            callTickerJob?.cancel()
            callTickerJob = null
        }

        // 3. Music progress ticker (only when expanded and playing to save battery)
        val music = activeEvents["music"] as? IslandEvent.Music
        if (music != null && music.isPlaying && music.durationMs > 0L && _state.value.mode == IslandMode.EXPANDED) {
            if (musicTickerJob?.isActive != true) {
                startMusicTicker()
            }
        } else {
            musicTickerJob?.cancel()
            musicTickerJob = null
        }
    }

    private fun startTimerTicker() {
        timerTickerJob?.cancel()
        timerTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = activeEvents["timer"] as? IslandEvent.Timer ?: break
                if (!current.isRunning) break

                if (current.remainingSeconds > 0) {
                    val updated = current.copy(remainingSeconds = current.remainingSeconds - 1)
                    activeEvents["timer"] = updated
                    refreshStateSnapshot()
                } else {
                    dismissEvent("timer")
                    break
                }
            }
        }
    }

    private fun startCallTicker() {
        callTickerJob?.cancel()
        callTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = activeEvents["call"] as? IslandEvent.IncomingCall ?: break
                if (current.status != CallStatus.ACTIVE || current.startTimeMs <= 0L) break

                val elapsed = ((System.currentTimeMillis() - current.startTimeMs) / 1000L).toInt().coerceAtLeast(0)
                val updated = current.copy(durationSeconds = elapsed)
                activeEvents["call"] = updated
                refreshStateSnapshot()
            }
        }
    }

    private fun startMusicTicker() {
        musicTickerJob?.cancel()
        musicTickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = activeEvents["music"] as? IslandEvent.Music ?: break
                if (!current.isPlaying || _state.value.mode != IslandMode.EXPANDED) break

                val nowElapsed = SystemClock.elapsedRealtime()
                val delta = ((nowElapsed - current.lastPositionUpdateMs).coerceAtLeast(0L) * current.playbackSpeed).toLong()
                val computedPos = (current.progressMs + delta).coerceIn(0L, current.durationMs.coerceAtLeast(1L))
                val updated = current.copy(
                    progressMs = computedPos,
                    lastPositionUpdateMs = nowElapsed
                )
                activeEvents["music"] = updated
                refreshStateSnapshot()
            }
        }
    }

    private fun refreshStateSnapshot() {
        val current = _state.value
        val primary = current.primaryEvent?.let { activeEvents[it.id] }
        val secondary = current.secondaryEvent?.let { activeEvents[it.id] }
        _state.value = current.copy(primaryEvent = primary, secondaryEvent = secondary)
    }

    private fun scheduleAutoCollapse(delayMs: Long) {
        autoCollapseJob?.cancel()
        autoCollapseJob = scope.launch {
            delay(delayMs)
            collapseIsland()
        }
    }

    private fun getTopPriorityEvent(): IslandEvent? =
        activeEvents.values.maxByOrNull { it.priority }

    private fun getSecondaryEvent(primary: IslandEvent?): IslandEvent? {
        if (primary == null) return null
        return activeEvents.values
            .filter { it.id != primary.id }
            .maxByOrNull { it.priority }
    }

    private fun isFeatureEnabled(event: IslandEvent, settings: IslandSettings): Boolean {
        return when (event) {
            is IslandEvent.Music -> settings.musicEnabled
            is IslandEvent.Charging -> settings.chargingEnabled
            is IslandEvent.Notification -> settings.notificationsEnabled
            is IslandEvent.IncomingCall -> settings.callsEnabled
            is IslandEvent.Timer, is IslandEvent.Stopwatch -> settings.timerEnabled
            is IslandEvent.Volume -> settings.volumeEnabled
            is IslandEvent.Connectivity -> settings.bluetoothEnabled
            is IslandEvent.Ringer -> settings.systemEventsEnabled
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

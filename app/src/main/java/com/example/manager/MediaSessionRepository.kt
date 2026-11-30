package com.example.manager

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import com.example.model.IslandEvent
import com.example.service.DynamicIslandNotificationService

class MediaSessionRepository(
    private val context: Context,
    private val onMusicUpdated: (IslandEvent.Music?) -> Unit
) {
    private data class MediaFallback(
        val packageName: String?,
        val title: String?,
        val artist: String?,
        val artwork: Bitmap?
    )

    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val listenerComponent =
        ComponentName(context, DynamicIslandNotificationService::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activeController: MediaController? = null
    private var isObservingSessions = false
    private var lastEmittedPlaying = false

    private val tokenFallbacks = LinkedHashMap<MediaSession.Token, MediaFallback>()

    private var lastArtTrackKey: String? = null
    private var lastArtUri: String? = null
    private var lastDirectBitmap: Bitmap? = null
    private var lastScaledArt: Bitmap? = null

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            selectPrimaryController(controllers)
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            emitCurrentState()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            val code = state?.state ?: PlaybackState.STATE_NONE
            if (isStoppedState(code)) {
                if (!refreshActiveSessions()) {
                    detachCurrentController()
                    onMusicUpdated(null)
                }
            } else {
                emitCurrentState()
            }
        }

        override fun onSessionDestroyed() {
            val destroyedToken = activeController?.sessionToken
            if (destroyedToken != null) {
                tokenFallbacks.remove(destroyedToken)
            }
            detachCurrentController()
            if (!refreshActiveSessions()) {
                onMusicUpdated(null)
            }
        }
    }

    fun startObserving() {
        if (isObservingSessions) {
            refreshActiveSessions()
            return
        }
        val hasAccess = NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
        if (!hasAccess || mediaSessionManager == null) return

        try {
            mediaSessionManager.addOnActiveSessionsChangedListener(
                sessionsChangedListener,
                listenerComponent,
                mainHandler
            )
            isObservingSessions = true
            refreshActiveSessions()
        } catch (_: SecurityException) {
            isObservingSessions = false
        }
    }

    fun stopObserving() {
        if (isObservingSessions) {
            try {
                mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            } catch (_: Exception) {
            }
            isObservingSessions = false
        }
        detachCurrentController()
    }

    fun refreshActiveSessions(): Boolean {
        val hasAccess = NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
        if (!hasAccess || mediaSessionManager == null) return false

        return try {
            val controllers = mediaSessionManager.getActiveSessions(listenerComponent)
            selectPrimaryController(controllers)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun attachFromToken(
        token: MediaSession.Token,
        packageName: String? = null,
        fallbackTitle: String? = null,
        fallbackArtist: String? = null,
        fallbackArt: Bitmap? = null
    ) {
        if (!fallbackTitle.isNullOrBlank() || !fallbackArtist.isNullOrBlank() || fallbackArt != null) {
            val previous = tokenFallbacks[token]
            tokenFallbacks[token] = MediaFallback(
                packageName = packageName ?: previous?.packageName,
                title = fallbackTitle?.takeIf { it.isNotBlank() } ?: previous?.title,
                artist = fallbackArtist?.takeIf { it.isNotBlank() } ?: previous?.artist,
                artwork = fallbackArt ?: previous?.artwork
            )
            if (tokenFallbacks.size > 12) {
                val oldestKey = tokenFallbacks.keys.firstOrNull()
                if (oldestKey != null && oldestKey != activeController?.sessionToken) {
                    tokenFallbacks.remove(oldestKey)
                }
            }
        }

        try {
            val currentToken = activeController?.sessionToken
            if (currentToken == token) {
                emitCurrentState()
                return
            }
            val candidate = MediaController(context, token)
            val currentIsPlaying = isPlayingState(activeController?.playbackState?.state)
            val candidateIsPlaying = isPlayingState(candidate.playbackState?.state)
            if (activeController == null || !currentIsPlaying || candidateIsPlaying) {
                setActiveController(candidate)
            }
        } catch (_: Exception) {
        }
    }

    fun onMediaNotificationRemoved(token: MediaSession.Token?, packageName: String) {
        if (token != null) {
            tokenFallbacks.remove(token)
        }
        val active = activeController ?: return
        val matchesActive = (token != null && active.sessionToken == token) ||
            (token == null && active.packageName == packageName)

        if (matchesActive && !isPlayingState(active.playbackState?.state)) {
            detachCurrentController()
            if (!refreshActiveSessions()) {
                onMusicUpdated(null)
            }
        } else {
            refreshActiveSessions()
        }
    }

    private fun selectPrimaryController(controllers: List<MediaController>?) {
        if (controllers.isNullOrEmpty()) {
            detachCurrentController()
            onMusicUpdated(null)
            return
        }

        // 1. Prefer actively playing/buffering controller
        // 2. Otherwise keep currently attached paused controller if still valid
        // 3. Otherwise pick another paused controller with usable metadata
        val preferred = controllers.firstOrNull { ctrl ->
            isPlayingState(ctrl.playbackState?.state)
        } ?: controllers.firstOrNull { ctrl ->
            ctrl.sessionToken == activeController?.sessionToken &&
                !isStoppedState(ctrl.playbackState?.state) &&
                hasUsableMetadata(ctrl)
        } ?: controllers.firstOrNull { ctrl ->
            !isStoppedState(ctrl.playbackState?.state) &&
                hasUsableMetadata(ctrl)
        }

        if (preferred == null) {
            detachCurrentController()
            onMusicUpdated(null)
            return
        }

        if (activeController?.sessionToken != preferred.sessionToken) {
            setActiveController(preferred)
        } else {
            emitCurrentState()
        }
    }

    private fun hasUsableMetadata(controller: MediaController): Boolean {
        val meta = controller.metadata
        val metaTitle = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        if (!metaTitle.isNullOrBlank()) return true
        val fallback = tokenFallbacks[controller.sessionToken]
        return !fallback?.title.isNullOrBlank()
    }

    private fun setActiveController(controller: MediaController) {
        detachCurrentController()
        activeController = controller
        try {
            controller.registerCallback(controllerCallback, mainHandler)
        } catch (_: Exception) {
        }
        emitCurrentState()
    }

    private fun detachCurrentController() {
        activeController?.let {
            try {
                it.unregisterCallback(controllerCallback)
            } catch (_: Exception) {
            }
        }
        activeController = null
        lastEmittedPlaying = false
    }

    private fun emitCurrentState() {
        val controller = activeController ?: run {
            onMusicUpdated(null)
            return
        }

        val metadata = controller.metadata
        val playbackState = controller.playbackState
        val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE

        if (isStoppedState(stateCode)) {
            onMusicUpdated(null)
            return
        }

        val fallback = tokenFallbacks[controller.sessionToken]
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?.takeIf { it.isNotBlank() }
            ?: fallback?.title
                ?.takeIf { it.isNotBlank() }
            ?: ""

        if (title.isBlank()) {
            // Wait for onMetadataChanged or notification update instead of showing an empty shell
            return
        }

        val pkg = controller.packageName ?: fallback?.packageName
        val appName = resolveAppName(pkg)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                ?.takeIf { it.isNotBlank() }
            ?: fallback?.artist
                ?.takeIf { it.isNotBlank() }
            ?: appName

        val isPlaying = when {
            isPlayingState(stateCode) -> true
            isTransitioningTrackState(stateCode) -> lastEmittedPlaying
            else -> false
        }
        lastEmittedPlaying = isPlaying

        val durationMs = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val rawPositionMs = (playbackState?.position ?: 0L).coerceAtLeast(0L)
        val stateUpdateElapsed = playbackState?.lastPositionUpdateTime ?: 0L
        val nowElapsed = SystemClock.elapsedRealtime()
        val speed = (playbackState?.playbackSpeed ?: 1f).let { if (it > 0f) it else 1f }

        val computedPositionMs = if (isPlaying && stateUpdateElapsed > 0L && nowElapsed >= stateUpdateElapsed) {
            rawPositionMs + ((nowElapsed - stateUpdateElapsed) * speed).toLong()
        } else {
            rawPositionMs
        }.let { pos ->
            if (durationMs > 0L) pos.coerceIn(0L, durationMs) else pos
        }

        val trackKey = "${pkg.orEmpty()}|$title|$artist"
        val albumArt = resolveAlbumArt(metadata, trackKey, fallback)

        onMusicUpdated(
            IslandEvent.Music(
                id = "music",
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                albumArt = albumArt,
                packageName = pkg,
                appName = appName,
                progressMs = computedPositionMs,
                durationMs = durationMs,
                lastPositionUpdateMs = nowElapsed,
                playbackSpeed = speed
            )
        )
    }

    private fun isPlayingState(state: Int?): Boolean = when (state) {
        PlaybackState.STATE_PLAYING,
        PlaybackState.STATE_BUFFERING,
        PlaybackState.STATE_CONNECTING,
        PlaybackState.STATE_FAST_FORWARDING,
        PlaybackState.STATE_REWINDING -> true
        else -> false
    }

    private fun isTransitioningTrackState(state: Int?): Boolean = when (state) {
        PlaybackState.STATE_SKIPPING_TO_NEXT,
        PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
        PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> true
        else -> false
    }

    private fun isStoppedState(state: Int?): Boolean = when (state) {
        null,
        PlaybackState.STATE_NONE,
        PlaybackState.STATE_STOPPED,
        PlaybackState.STATE_ERROR -> true
        else -> false
    }

    fun togglePlayPause(): Boolean {
        val controller = activeController ?: return false
        val state = controller.playbackState?.state
        return try {
            if (isPlayingState(state)) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun skipToNext(): Boolean {
        val controller = activeController ?: return false
        return try {
            controller.transportControls.skipToNext()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun skipToPrevious(): Boolean {
        val controller = activeController ?: return false
        return try {
            controller.transportControls.skipToPrevious()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun seekTo(positionMs: Long): Boolean {
        val controller = activeController ?: return false
        return try {
            controller.transportControls.seekTo(positionMs.coerceAtLeast(0L))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openMediaApp(): Boolean {
        val controller = activeController ?: return false
        return try {
            val sessionIntent = controller.sessionActivity
            if (sessionIntent != null) {
                sessionIntent.send()
                true
            } else {
                val pkg = controller.packageName ?: return false
                val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    true
                } else {
                    false
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveAppName(packageName: String?): String {
        if (packageName.isNullOrBlank()) return "Media"
        return try {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }
    }

    private fun resolveAlbumArt(
        metadata: MediaMetadata?,
        trackKey: String,
        fallback: MediaFallback?
    ): Bitmap? {
        val directBitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        if (directBitmap != null) {
            if (lastArtTrackKey == trackKey && lastDirectBitmap === directBitmap && lastScaledArt != null) {
                return lastScaledArt
            }
            val scaled = scaleBitmapSafely(directBitmap, 256)
            lastArtTrackKey = trackKey
            lastDirectBitmap = directBitmap
            lastArtUri = null
            lastScaledArt = scaled
            return scaled
        }

        val uriString = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)

        if (!uriString.isNullOrBlank()) {
            if (lastArtTrackKey == trackKey && lastArtUri == uriString && lastScaledArt != null) {
                return lastScaledArt
            }
            val uri = Uri.parse(uriString)
            val scheme = uri.scheme?.lowercase()
            if (scheme == "content" || scheme == "file" || scheme == "android.resource") {
                try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val decoded = BitmapFactory.decodeStream(stream)
                        if (decoded != null) {
                            val scaled = scaleBitmapSafely(decoded, 256)
                            lastArtTrackKey = trackKey
                            lastDirectBitmap = null
                            lastArtUri = uriString
                            lastScaledArt = scaled
                            return scaled
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }

        return fallback?.artwork
    }

    private fun scaleBitmapSafely(source: Bitmap, maxDim: Int): Bitmap {
        if (source.width <= maxDim && source.height <= maxDim) return source
        val ratio = minOf(maxDim.toFloat() / source.width, maxDim.toFloat() / source.height)
        val w = (source.width * ratio).toInt().coerceAtLeast(1)
        val h = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }
}

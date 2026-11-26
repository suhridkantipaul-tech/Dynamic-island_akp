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
import androidx.core.app.NotificationManagerCompat
import com.example.model.IslandEvent
import com.example.service.DynamicIslandNotificationService

class MediaSessionRepository(
    private val context: Context,
    private val onMusicUpdated: (IslandEvent.Music?) -> Unit
) {
    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val listenerComponent =
        ComponentName(context, DynamicIslandNotificationService::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activeController: MediaController? = null
    private var isObservingSessions = false

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            selectPrimaryController(controllers)
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            emitCurrentState()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            if (state == null || state.state == PlaybackState.STATE_NONE || state.state == PlaybackState.STATE_STOPPED) {
                refreshActiveSessions()
            } else {
                emitCurrentState()
            }
        }

        override fun onSessionDestroyed() {
            detachCurrentController()
            onMusicUpdated(null)
            refreshActiveSessions()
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

    fun refreshActiveSessions() {
        val hasAccess = NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
        if (!hasAccess || mediaSessionManager == null) return

        try {
            val controllers = mediaSessionManager.getActiveSessions(listenerComponent)
            selectPrimaryController(controllers)
        } catch (_: SecurityException) {
            // Permission revoked
        }
    }

    fun attachFromToken(token: MediaSession.Token) {
        try {
            val currentToken = activeController?.sessionToken
            if (currentToken == token) {
                emitCurrentState()
                return
            }
            val controller = MediaController(context, token)
            setActiveController(controller)
        } catch (_: Exception) {
        }
    }

    private fun selectPrimaryController(controllers: List<MediaController>?) {
        if (controllers.isNullOrEmpty()) {
            detachCurrentController()
            onMusicUpdated(null)
            return
        }

        // Prefer actively playing/buffering controller; otherwise keep paused session if metadata exists
        val preferred = controllers.firstOrNull { ctrl ->
            val st = ctrl.playbackState?.state
            st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        } ?: controllers.firstOrNull { ctrl ->
            val st = ctrl.playbackState?.state
            ctrl.metadata != null && st != PlaybackState.STATE_STOPPED && st != PlaybackState.STATE_NONE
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
    }

    private fun emitCurrentState() {
        val controller = activeController ?: run {
            onMusicUpdated(null)
            return
        }

        val metadata = controller.metadata
        val playbackState = controller.playbackState
        val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE

        if (stateCode == PlaybackState.STATE_NONE || stateCode == PlaybackState.STATE_STOPPED) {
            onMusicUpdated(null)
            return
        }

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""

        if (title.isBlank()) {
            // Avoid rendering empty media shell
            return
        }

        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: resolveAppName(controller.packageName)

        val durationMs = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val positionMs = (playbackState?.position ?: 0L).coerceAtLeast(0L)
        val lastUpdateMs = playbackState?.lastPositionUpdateTime ?: System.currentTimeMillis()
        val speed = playbackState?.playbackSpeed ?: 1f
        val isPlaying = stateCode == PlaybackState.STATE_PLAYING || stateCode == PlaybackState.STATE_BUFFERING

        val albumArt = extractAlbumArt(metadata)

        onMusicUpdated(
            IslandEvent.Music(
                id = "music",
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                albumArt = albumArt,
                packageName = controller.packageName,
                appName = resolveAppName(controller.packageName),
                progressMs = positionMs,
                durationMs = durationMs,
                lastPositionUpdateMs = lastUpdateMs,
                playbackSpeed = speed
            )
        )
    }

    fun togglePlayPause(): Boolean {
        val controller = activeController ?: return false
        val state = controller.playbackState?.state
        return try {
            if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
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
                val launchIntent = context.packageManager.getLaunchIntentForPackage(controller.packageName)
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

    private fun extractAlbumArt(metadata: MediaMetadata?): Bitmap? {
        if (metadata == null) return null

        val directBitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        if (directBitmap != null) {
            return scaleBitmapSafely(directBitmap, 256)
        }

        val uriString = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)

        if (!uriString.isNullOrBlank()) {
            try {
                val uri = Uri.parse(uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val decoded = BitmapFactory.decodeStream(stream)
                    if (decoded != null) {
                        return scaleBitmapSafely(decoded, 256)
                    }
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun scaleBitmapSafely(source: Bitmap, maxDim: Int): Bitmap {
        if (source.width <= maxDim && source.height <= maxDim) return source
        val ratio = minOf(maxDim.toFloat() / source.width, maxDim.toFloat() / source.height)
        val w = (source.width * ratio).toInt().coerceAtLeast(1)
        val h = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }
}

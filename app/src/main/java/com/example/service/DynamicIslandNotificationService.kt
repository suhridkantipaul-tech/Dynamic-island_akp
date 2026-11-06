package com.example.service

import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.model.IslandEvent

class DynamicIslandNotificationService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val packageName = sbn.packageName ?: return

        // Ignore our own notifications
        if (packageName == applicationContext.packageName) return

        val preferences = IslandPreferences.getInstance(applicationContext)
        val settings = preferences.settings.value
        val stateManager = IslandStateManager.getInstance(applicationContext)

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        // 1. Check for Media Session notification (Spotify, YouTube Music, etc.)
        val mediaSessionToken = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION) as? MediaSession.Token
        }

        if (mediaSessionToken != null && settings.musicEnabled) {
            try {
                val controller = MediaController(applicationContext, mediaSessionToken)
                val metadata = controller.metadata
                val playbackState = controller.playbackState

                val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                    ?: "Now Playing"
                val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                    ?: "Music"
                val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING
                val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 180_000L
                val position = playbackState?.position ?: 0L

                stateManager.postEvent(
                    IslandEvent.Music(
                        id = "music",
                        title = title,
                        artist = artist,
                        isPlaying = isPlaying,
                        progressMs = position,
                        durationMs = if (duration > 0) duration else 180_000L
                    ),
                    autoExpand = false
                )
                return
            } catch (_: Exception) {
                // Fallback to normal notification processing
            }
        }

        // 2. Standard Incoming Notification
        if (!settings.notificationsEnabled) return
        if (sbn.isOngoing) return // Don't interrupt for persistent background services

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: ""

        if (title.isBlank() && text.isBlank()) return

        val pm = packageManager
        val appName = try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }

        val appIcon = extractIconBitmap(notification, pm, packageName)

        stateManager.postEvent(
            IslandEvent.Notification(
                id = "notif_${sbn.id}_${sbn.postTime}",
                appName = appName,
                packageName = packageName,
                title = title.ifBlank { appName },
                text = text,
                appIcon = appIcon,
                postTime = sbn.postTime
            ),
            autoExpand = true,
            temporaryDurationMs = settings.autoCollapseSeconds * 1000L + 2000L
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val stateManager = IslandStateManager.getInstance(applicationContext)
        stateManager.dismissEvent("notif_${sbn.id}_${sbn.postTime}")
    }

    private fun extractIconBitmap(
        notification: Notification,
        pm: PackageManager,
        packageName: String
    ): Bitmap? {
        return try {
            // Try large icon first
            val largeIcon = notification.getLargeIcon()
            if (largeIcon != null) {
                val drawable = largeIcon.loadDrawable(applicationContext)
                return drawableToBitmap(drawable)
            }
            // Fallback to app icon
            val appDrawable = pm.getApplicationIcon(packageName)
            drawableToBitmap(appDrawable)
        } catch (_: Exception) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable?): Bitmap? {
        if (drawable == null) return null
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}

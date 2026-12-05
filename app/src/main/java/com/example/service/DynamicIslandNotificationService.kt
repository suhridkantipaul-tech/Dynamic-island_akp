package com.example.service

import android.app.Notification
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.session.MediaSession
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.IslandPreferences
import com.example.manager.IslandStateManager
import com.example.model.IslandEvent

class DynamicIslandNotificationService : NotificationListenerService() {

    private var activeSystemRecorderNotifKey: String? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        val stateManager = IslandStateManager.getInstance(applicationContext)
        stateManager.startSystemIntegrations()

        val settings = IslandPreferences.getInstance(applicationContext).settings.value
        try {
            activeNotifications?.forEach { sbn ->
                if (settings.musicEnabled) {
                    forwardMediaNotificationIfPresent(sbn, stateManager)
                }
                if (settings.screenRecordingEnabled) {
                    checkSystemScreenRecorderNotification(sbn, stateManager)
                }
            }
        } catch (_: Exception) {
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        IslandStateManager.getInstance(applicationContext).mediaRepository.stopObserving()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val packageName = sbn.packageName ?: return
        if (packageName == applicationContext.packageName) return

        val preferences = IslandPreferences.getInstance(applicationContext)
        val settings = preferences.settings.value
        val stateManager = IslandStateManager.getInstance(applicationContext)

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        // 1. Route MediaSession notifications to MediaSessionRepository (never show duplicate popup)
        val mediaSessionToken = extractMediaToken(notification)
        if (mediaSessionToken != null) {
            if (settings.musicEnabled) {
                forwardMediaNotificationIfPresent(sbn, stateManager)
            }
            return
        }

        // 2. Route Call notifications (Dialer, WhatsApp, Telegram, Meet) to CallMonitor
        val isCallNotification = notification.category == Notification.CATEGORY_CALL ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                extras.getString(Notification.EXTRA_TEMPLATE)?.contains("CallStyle") == true)

        if (isCallNotification) {
            if (settings.callsEnabled) {
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                    ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
                    ?: ""
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
                val callerPhoto = extractLargeIcon(notification, 128)
                stateManager.callMonitor.onCallNotificationPosted(
                    key = sbn.key,
                    notification = notification,
                    title = title,
                    text = text,
                    photo = callerPhoto,
                    hideCallerDetails = settings.hideCallerDetails
                )
            }
            return
        }

        // 3. Detect system screen recording notifications (HyperOS / MIUI / AOSP SystemUI)
        if (settings.screenRecordingEnabled && checkSystemScreenRecorderNotification(sbn, stateManager)) {
            return
        }

        // 4. Standard Incoming Notifications
        if (!settings.notificationsEnabled) return

        // Filter out ongoing background services and group summaries
        if (sbn.isOngoing) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notification.flags and Notification.FLAG_LOCAL_ONLY) != 0 && packageName == "android") return

        // Respect user-configured allowed app list when enabled
        if (settings.filterNotificationApps && !settings.allowedNotificationPackages.contains(packageName)) {
            return
        }

        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim() ?: ""
        val rawText = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim() ?: ""

        if (rawTitle.isBlank() && rawText.isBlank()) return

        val pm = packageManager
        val appName = try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }

        val appIcon = extractAppOrLargeIcon(notification, pm, packageName)

        val displayTitle = if (settings.privacyHideNotifContent) appName else rawTitle.ifBlank { appName }
        val displayText = if (settings.privacyHideNotifContent) "New notification" else rawText

        stateManager.postNotificationIfUnique(
            event = IslandEvent.Notification(
                id = "notif_${sbn.key.hashCode()}",
                notificationKey = sbn.key,
                appName = appName,
                packageName = packageName,
                title = displayTitle,
                text = displayText,
                appIcon = appIcon,
                contentIntent = notification.contentIntent,
                isPrivateRedacted = settings.privacyHideNotifContent,
                postTime = sbn.postTime
            ),
            autoCollapseMs = settings.autoCollapseSeconds * 1000L + 1500L
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val stateManager = IslandStateManager.getInstance(applicationContext)
        stateManager.callMonitor.onCallNotificationRemoved(sbn.key)
        stateManager.dismissEvent("notif_${sbn.key.hashCode()}")

        if (activeSystemRecorderNotifKey == sbn.key) {
            activeSystemRecorderNotifKey = null
            if (!ScreenRecordService.isServiceRecording) {
                stateManager.onScreenRecordingStopped()
            }
        }

        val notification = sbn.notification
        val mediaToken = notification?.let { extractMediaToken(it) }
        val isMediaStyle = notification?.extras?.getString(Notification.EXTRA_TEMPLATE)
            ?.contains("MediaStyle") == true
        if (mediaToken != null || isMediaStyle) {
            stateManager.onMediaNotificationRemoved(mediaToken, sbn.packageName ?: "")
        }
    }

    private fun checkSystemScreenRecorderNotification(
        sbn: StatusBarNotification,
        stateManager: IslandStateManager
    ): Boolean {
        if (ScreenRecordService.isServiceRecording) return false
        val pkg = sbn.packageName ?: return false
        val isSystemRecorderPkg = pkg == "com.miui.screenrecorder" ||
            pkg == "com.android.systemui" ||
            pkg.contains("screenrecorder", ignoreCase = true)
        if (!isSystemRecorderPkg || !sbn.isOngoing) return false

        val extras = sbn.notification?.extras ?: return false
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.lowercase() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.lowercase() ?: ""
        val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            sbn.notification?.channelId?.lowercase() ?: ""
        } else ""

        val looksLikeRecording = pkg == "com.miui.screenrecorder" ||
            channelId.contains("screen_record") ||
            channelId.contains("screenrecord") ||
            title.contains("recording screen") ||
            title.contains("screen recording") ||
            text.contains("recording screen") ||
            text.contains("tap to stop")

        if (looksLikeRecording && !title.contains("saved") && !text.contains("saved")) {
            if (activeSystemRecorderNotifKey != sbn.key) {
                activeSystemRecorderNotifKey = sbn.key
                stateManager.onScreenRecordingStarted(
                    startTimeMs = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    isSystemRecorder = true
                )
            }
            return true
        }
        return false
    }

    private fun forwardMediaNotificationIfPresent(
        sbn: StatusBarNotification,
        stateManager: IslandStateManager
    ) {
        val notification = sbn.notification ?: return
        val token = extractMediaToken(notification) ?: return
        val extras = notification.extras
        val fallbackTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        val fallbackArtist = (extras?.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_SUB_TEXT))?.toString()?.trim()
        val fallbackArt = extractLargeIcon(notification, 256)

        stateManager.onMediaNotificationToken(
            token = token,
            packageName = sbn.packageName,
            fallbackTitle = fallbackTitle,
            fallbackArtist = fallbackArtist,
            fallbackArt = fallbackArt
        )
    }

    private fun extractMediaToken(notification: Notification): MediaSession.Token? {
        val extras = notification.extras ?: return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION) as? MediaSession.Token
        }
    }

    private fun extractLargeIcon(notification: Notification, maxPx: Int = 128): Bitmap? {
        return try {
            val largeIcon = notification.getLargeIcon() ?: return null
            val drawable = largeIcon.loadDrawable(applicationContext)
            drawableToBitmap(drawable, maxPx)
        } catch (_: Exception) {
            null
        }
    }

    private fun extractAppOrLargeIcon(
        notification: Notification,
        pm: PackageManager,
        packageName: String
    ): Bitmap? {
        extractLargeIcon(notification, 128)?.let { return it }
        return try {
            val appDrawable = pm.getApplicationIcon(packageName)
            drawableToBitmap(appDrawable, 96)
        } catch (_: Exception) {
            null
        }
    }

    private fun drawableToBitmap(drawable: Drawable?, targetMaxPx: Int): Bitmap? {
        if (drawable == null) return null
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width <= targetMaxPx && bmp.height <= targetMaxPx) return bmp
            val ratio = minOf(targetMaxPx.toFloat() / bmp.width, targetMaxPx.toFloat() / bmp.height)
            return Bitmap.createScaledBitmap(
                bmp,
                (bmp.width * ratio).toInt().coerceAtLeast(1),
                (bmp.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        }
        val width = (if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else targetMaxPx)
            .coerceAtMost(targetMaxPx)
        val height = (if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else targetMaxPx)
            .coerceAtMost(targetMaxPx)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}

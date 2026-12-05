package com.example.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.manager.IslandStateManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScreenRecordService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var pendingVideoUri: Uri? = null
    private var pendingPfd: ParcelFileDescriptor? = null

    private var startTimeMs: Long = 0L
    private var isStopping = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            mainHandler.post {
                stopRecordingAndSelf()
            }
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width > 0 && height > 0) {
                virtualDisplay?.resize(width, height, resources.displayMetrics.densityDpi)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_RECORDING -> {
                stopRecordingAndSelf()
                return START_NOT_STICKY
            }

            ACTION_START_RECORDING -> {
                if (mediaProjection != null) {
                    return START_NOT_STICKY
                }
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (resultCode != Activity.RESULT_OK || resultData == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                createNotificationChannel()
                val notification = buildRecordingNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                if (!beginCapture(resultCode, resultData)) {
                    stopRecordingAndSelf()
                    return START_NOT_STICKY
                }
                return START_NOT_STICKY
            }
        }

        stopSelf()
        return START_NOT_STICKY
    }

    private fun beginCapture(resultCode: Int, data: Intent): Boolean {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            ?: return false

        return try {
            val projection = manager.getMediaProjection(resultCode, data) ?: return false
            mediaProjection = projection
            projection.registerCallback(projectionCallback, mainHandler)

            val (recordW, recordH, densityDpi) = resolveCaptureDimensions()
            val recorder = createMediaRecorderCompat()
            configureMediaRecorder(recorder, recordW, recordH)
            mediaRecorder = recorder

            virtualDisplay = projection.createVirtualDisplay(
                "DynamicIslandScreenRecord",
                recordW,
                recordH,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface,
                null,
                mainHandler
            )

            recorder.start()
            startTimeMs = System.currentTimeMillis()
            isServiceRecording = true

            IslandStateManager.getInstance(applicationContext)
                .onScreenRecordingStarted(startTimeMs = startTimeMs, isSystemRecorder = false)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveCaptureDimensions(): Triple<Int, Int, Int> {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val rawW: Int
        val rawH: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            rawW = bounds.width()
            rawH = bounds.height()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            rawW = metrics.widthPixels
            rawH = metrics.heightPixels
        }
        val densityDpi = resources.displayMetrics.densityDpi

        // Cap short edge at 1080px and align to multiples of 16 for hardware video encoder stability
        val minEdge = minOf(rawW, rawH).coerceAtLeast(360)
        val scale = if (minEdge > 1080) 1080f / minEdge else 1f
        val scaledW = (((rawW * scale).toInt() / 16) * 16).coerceAtLeast(320)
        val scaledH = (((rawH * scale).toInt() / 16) * 16).coerceAtLeast(320)
        return Triple(scaledW, scaledH, densityDpi)
    }

    private fun createMediaRecorderCompat(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    private fun configureMediaRecorder(recorder: MediaRecorder, width: Int, height: Int) {
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
        recorder.setVideoSize(width, height)
        recorder.setVideoEncodingBitRate(6_000_000)
        recorder.setVideoFrameRate(30)

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "DynamicIsland_$timestamp.mp4"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/DynamicIsland")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            pendingVideoUri = uri
            val pfd = uri?.let { contentResolver.openFileDescriptor(it, "w") }
            pendingPfd = pfd
            if (pfd != null) {
                recorder.setOutputFile(pfd.fileDescriptor)
            } else {
                val fallbackFile = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), fileName)
                recorder.setOutputFile(fallbackFile.absolutePath)
            }
        } else {
            val dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: filesDir
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, fileName)
            recorder.setOutputFile(outFile.absolutePath)
        }

        recorder.prepare()
    }

    private fun stopRecordingAndSelf() {
        if (isStopping) return
        isStopping = true

        val elapsedSeconds = if (startTimeMs > 0L) {
            ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(0)
        } else 0

        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null

        try {
            virtualDisplay?.release()
        } catch (_: Exception) {
        }
        virtualDisplay = null

        try {
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        } catch (_: Exception) {
        }
        mediaProjection = null

        try {
            pendingPfd?.close()
        } catch (_: Exception) {
        }
        pendingPfd = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pendingVideoUri?.let { uri ->
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.Video.Media.IS_PENDING, 0)
                    }
                    contentResolver.update(uri, values, null, null)
                } catch (_: Exception) {
                }
            }
        }
        pendingVideoUri = null

        val wasRecording = isServiceRecording
        isServiceRecording = false
        startTimeMs = 0L

        if (wasRecording) {
            IslandStateManager.getInstance(applicationContext)
                .onScreenRecordingStopped(durationSeconds = elapsedSeconds)
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Screen Recording",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active MediaProjection screen capture session"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildRecordingNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ScreenRecordService::class.java).apply { action = ACTION_STOP_RECORDING },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Screen Recording Active")
            .setContentText("Recording screen via Dynamic Island")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop", stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        isServiceRecording = false
        if (!isStopping) {
            stopRecordingAndSelf()
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "dynamic_island_screen_record_channel"
        const val NOTIFICATION_ID = 1002
        const val ACTION_START_RECORDING = "com.example.action.START_SCREEN_RECORDING"
        const val ACTION_STOP_RECORDING = "com.example.action.STOP_SCREEN_RECORDING"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"

        @Volatile
        var isServiceRecording: Boolean = false
            private set

        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, ScreenRecordService::class.java).apply {
                action = ACTION_START_RECORDING
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ScreenRecordService::class.java).apply {
                action = ACTION_STOP_RECORDING
            }
            context.startService(intent)
        }
    }
}

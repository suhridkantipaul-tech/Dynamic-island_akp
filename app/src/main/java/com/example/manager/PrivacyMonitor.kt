package com.example.manager

import android.content.Context
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Handler
import android.os.Looper

/**
 * Monitors real device Camera and Microphone hardware activity using official system callbacks:
 * - CameraManager.AvailabilityCallback (API 21+, zero permissions required)
 * - AudioManager.AudioRecordingCallback (API 24+, zero permissions required)
 *
 * Never fabricates or simulates sensor activity.
 */
class PrivacyMonitor(
    private val context: Context,
    private val onSensorStateChanged: (cameraActive: Boolean, micActive: Boolean) -> Unit
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var isMonitoring = false
    private val activeCameraIds = mutableSetOf<String>()
    private var currentCameraActive = false
    private var currentMicActive = false

    private val clearCameraRunnable = Runnable {
        if (activeCameraIds.isEmpty() && currentCameraActive) {
            currentCameraActive = false
            emitIfNeeded()
        }
    }

    private var clearMicRunnable: Runnable? = null

    private val cameraCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            mainHandler.removeCallbacks(clearCameraRunnable)
            activeCameraIds.add(cameraId)
            if (!currentCameraActive) {
                currentCameraActive = true
                emitIfNeeded()
            }
        }

        override fun onCameraAvailable(cameraId: String) {
            activeCameraIds.remove(cameraId)
            if (activeCameraIds.isEmpty() && currentCameraActive) {
                // Brief debounce avoids dot flicker when camera lenses switch
                mainHandler.removeCallbacks(clearCameraRunnable)
                mainHandler.postDelayed(clearCameraRunnable, 220L)
            }
        }
    }

    private val audioRecordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
            updateMicFromConfigs(configs)
        }
    }

    fun startMonitoring() {
        if (isMonitoring) return
        isMonitoring = true

        try {
            cameraManager?.registerAvailabilityCallback(cameraCallback, mainHandler)
        } catch (_: Exception) {
        }

        try {
            audioManager?.let { am ->
                am.registerAudioRecordingCallback(audioRecordingCallback, mainHandler)
                updateMicFromConfigs(am.activeRecordingConfigurations)
            }
        } catch (_: Exception) {
        }
    }

    fun stopMonitoring() {
        if (!isMonitoring) return
        isMonitoring = false

        mainHandler.removeCallbacks(clearCameraRunnable)
        clearMicRunnable?.let { mainHandler.removeCallbacks(it) }
        clearMicRunnable = null

        try {
            cameraManager?.unregisterAvailabilityCallback(cameraCallback)
        } catch (_: Exception) {
        }

        try {
            audioManager?.unregisterAudioRecordingCallback(audioRecordingCallback)
        } catch (_: Exception) {
        }

        activeCameraIds.clear()
        currentCameraActive = false
        currentMicActive = false
        onSensorStateChanged(false, false)
    }

    private fun updateMicFromConfigs(configs: List<AudioRecordingConfiguration>?) {
        val activeNow = !configs.isNullOrEmpty()
        clearMicRunnable?.let { mainHandler.removeCallbacks(it) }
        clearMicRunnable = null

        if (activeNow) {
            if (!currentMicActive) {
                currentMicActive = true
                emitIfNeeded()
            }
        } else if (currentMicActive) {
            val runnable = Runnable {
                currentMicActive = false
                emitIfNeeded()
            }
            clearMicRunnable = runnable
            mainHandler.postDelayed(runnable, 220L)
        }
    }

    private fun emitIfNeeded() {
        onSensorStateChanged(currentCameraActive, currentMicActive)
    }
}

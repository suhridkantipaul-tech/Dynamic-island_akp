package com.example.manager

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.telecom.TelecomManager
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.model.CallStatus
import com.example.model.IslandEvent

class CallMonitor(
    private val context: Context,
    private val onCallUpdated: (IslandEvent.IncomingCall?, Boolean /* autoExpand */) -> Unit,
    private val onCallEnded: (CallStatus, Int /* durationSeconds */) -> Unit
) {
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    private val telecomManager =
        context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager

    private var isMonitoringTelephony = false
    private var lastTelephonyState = TelephonyManager.CALL_STATE_IDLE

    // Active call metadata harvested from Call Notifications or Telephony
    private var currentCallKey: String? = null
    private var currentCallerName: String = "Incoming Call"
    private var currentCallerNumber: String? = null
    private var currentCallerPhoto: Bitmap? = null
    private var currentContentIntent: PendingIntent? = null
    private var currentAnswerIntent: PendingIntent? = null
    private var currentDeclineIntent: PendingIntent? = null
    private var activeCallStartMs: Long = 0L

    private var telephonyCallback: Any? = null

    @Suppress("DEPRECATION")
    private var phoneStateListener: PhoneStateListener? = null

    fun startMonitoring() {
        if (isMonitoringTelephony) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val tm = telephonyManager ?: return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) {
                        handleTelephonyStateChange(state)
                    }
                }
                tm.registerTelephonyCallback(context.mainExecutor, callback)
                telephonyCallback = callback
            } else {
                @Suppress("DEPRECATION")
                val listener = object : PhoneStateListener() {
                    @Deprecated("Deprecated in Java")
                    override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                        if (!phoneNumber.isNullOrBlank()) {
                            currentCallerNumber = phoneNumber
                        }
                        handleTelephonyStateChange(state)
                    }
                }
                @Suppress("DEPRECATION")
                tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
                phoneStateListener = listener
            }
            isMonitoringTelephony = true
        } catch (_: SecurityException) {
            isMonitoringTelephony = false
        }
    }

    fun stopMonitoring() {
        if (!isMonitoringTelephony) return
        val tm = telephonyManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (telephonyCallback as? TelephonyCallback)?.let {
                    tm.unregisterTelephonyCallback(it)
                }
                telephonyCallback = null
            } else {
                @Suppress("DEPRECATION")
                phoneStateListener?.let {
                    tm.listen(it, PhoneStateListener.LISTEN_NONE)
                }
                phoneStateListener = null
            }
        } catch (_: Exception) {
        }
        isMonitoringTelephony = false
    }

    private fun handleTelephonyStateChange(state: Int) {
        if (state == lastTelephonyState) return
        val previous = lastTelephonyState
        lastTelephonyState = state

        when (state) {
            TelephonyManager.CALL_STATE_RINGING -> {
                activeCallStartMs = 0L
                emitCallEvent(CallStatus.INCOMING, autoExpand = true)
            }

            TelephonyManager.CALL_STATE_OFFHOOK -> {
                activeCallStartMs = System.currentTimeMillis()
                emitCallEvent(CallStatus.ACTIVE, autoExpand = false)
            }

            TelephonyManager.CALL_STATE_IDLE -> {
                val finalDuration = if (activeCallStartMs > 0L) {
                    ((System.currentTimeMillis() - activeCallStartMs) / 1000L).toInt().coerceAtLeast(0)
                } else 0

                val endStatus = when (previous) {
                    TelephonyManager.CALL_STATE_RINGING -> CallStatus.MISSED
                    TelephonyManager.CALL_STATE_OFFHOOK -> CallStatus.ENDED
                    else -> null
                }

                if (endStatus != null) {
                    onCallEnded(endStatus, finalDuration)
                }
                clearCachedCallData()
            }
        }
    }

    fun onCallNotificationPosted(
        key: String,
        notification: Notification,
        title: String,
        text: String,
        photo: Bitmap?,
        hideCallerDetails: Boolean
    ) {
        val isNewKey = currentCallKey != key
        currentCallKey = key
        if (title.isNotBlank()) {
            currentCallerName = title
        }
        if (text.isNotBlank() && !text.equals("Incoming call", ignoreCase = true)) {
            currentCallerNumber = text
        }
        if (photo != null) {
            currentCallerPhoto = photo
        }
        currentContentIntent = notification.contentIntent

        // Extract real Answer / Decline / Hang up actions from the notification
        currentAnswerIntent = null
        currentDeclineIntent = null
        notification.actions?.forEach { action ->
            val actionTitle = action.title?.toString()?.lowercase() ?: ""
            when {
                actionTitle.contains("answer") ||
                    actionTitle.contains("accept") ||
                    actionTitle.contains("reply") -> {
                    currentAnswerIntent = action.actionIntent
                }
                actionTitle.contains("decline") ||
                    actionTitle.contains("reject") ||
                    actionTitle.contains("hang") ||
                    actionTitle.contains("end") ||
                    actionTitle.contains("dismiss") -> {
                    currentDeclineIntent = action.actionIntent
                }
            }
        }

        // Determine status from notification text / state
        val status = when {
            lastTelephonyState == TelephonyManager.CALL_STATE_OFFHOOK -> CallStatus.ACTIVE
            text.contains("ongoing", ignoreCase = true) ||
                text.contains("in call", ignoreCase = true) ||
                (currentAnswerIntent == null && currentDeclineIntent != null) -> {
                if (activeCallStartMs == 0L) activeCallStartMs = System.currentTimeMillis()
                CallStatus.ACTIVE
            }
            else -> CallStatus.INCOMING
        }

        emitCallEvent(status, autoExpand = isNewKey && status == CallStatus.INCOMING, hideCallerDetails = hideCallerDetails)
    }

    fun onCallNotificationRemoved(key: String) {
        if (currentCallKey == key && lastTelephonyState == TelephonyManager.CALL_STATE_IDLE) {
            val finalDuration = if (activeCallStartMs > 0L) {
                ((System.currentTimeMillis() - activeCallStartMs) / 1000L).toInt().coerceAtLeast(0)
            } else 0
            val status = if (activeCallStartMs > 0L) CallStatus.ENDED else CallStatus.MISSED
            onCallEnded(status, finalDuration)
            clearCachedCallData()
        }
    }

    private fun emitCallEvent(
        status: CallStatus,
        autoExpand: Boolean,
        hideCallerDetails: Boolean = false
    ) {
        val hasAnswerPerm = hasAnswerPhoneCallsPermission()
        val canAnswer = currentAnswerIntent != null ||
            (hasAnswerPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        val canDecline = currentDeclineIntent != null ||
            (hasAnswerPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)

        val duration = if (status == CallStatus.ACTIVE && activeCallStartMs > 0L) {
            ((System.currentTimeMillis() - activeCallStartMs) / 1000L).toInt().coerceAtLeast(0)
        } else 0

        onCallUpdated(
            IslandEvent.IncomingCall(
                id = "call",
                callerName = if (hideCallerDetails) "Phone Call" else currentCallerName,
                callerNumber = if (hideCallerDetails) null else currentCallerNumber,
                callerPhoto = if (hideCallerDetails) null else currentCallerPhoto,
                status = status,
                startTimeMs = activeCallStartMs,
                durationSeconds = duration,
                canAnswerDirectly = canAnswer,
                canDeclineDirectly = canDecline,
                contentIntent = currentContentIntent,
                isPrivateRedacted = hideCallerDetails
            ),
            autoExpand
        )
    }

    fun answerCall(): Boolean {
        // 1. Prefer real notification PendingIntent action (works for Dialer & VoIP apps like WhatsApp)
        currentAnswerIntent?.let { intent ->
            try {
                intent.send()
                return true
            } catch (_: Exception) {
            }
        }

        // 2. Fallback to TelecomManager if ANSWER_PHONE_CALLS is explicitly granted
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasAnswerPhoneCallsPermission()) {
            try {
                @Suppress("DEPRECATION")
                telecomManager?.acceptRingingCall()
                return true
            } catch (_: Exception) {
            }
        }

        // 3. Otherwise open native call UI
        openCallScreen()
        return false
    }

    fun declineCall(): Boolean {
        // 1. Prefer real notification PendingIntent action
        currentDeclineIntent?.let { intent ->
            try {
                intent.send()
                return true
            } catch (_: Exception) {
            }
        }

        // 2. Fallback to TelecomManager.endCall() if ANSWER_PHONE_CALLS is granted (API 28+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && hasAnswerPhoneCallsPermission()) {
            try {
                @Suppress("DEPRECATION")
                return telecomManager?.endCall() == true
            } catch (_: Exception) {
            }
        }

        // 3. Otherwise open native call UI so user can decline safely
        openCallScreen()
        return false
    }

    fun openCallScreen(): Boolean {
        currentContentIntent?.let { pendingIntent ->
            try {
                pendingIntent.send()
                return true
            } catch (_: Exception) {
            }
        }

        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CONTACTS)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(dialIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun hasAnswerPhoneCallsPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ANSWER_PHONE_CALLS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            false
        }
    }

    private fun clearCachedCallData() {
        currentCallKey = null
        currentCallerName = "Incoming Call"
        currentCallerNumber = null
        currentCallerPhoto = null
        currentContentIntent = null
        currentAnswerIntent = null
        currentDeclineIntent = null
        activeCallStartMs = 0L
    }
}

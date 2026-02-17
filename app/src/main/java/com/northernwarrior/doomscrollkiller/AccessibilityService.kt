package com.northernwarrior.doomscrollkiller

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityEvent
import android.util.Log
import android.widget.Toast
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.content.Intent
import android.app.NotificationManager
import android.app.NotificationChannel
import androidx.core.app.NotificationCompat

class MonitoringAccessibilityService : AccessibilityService() {
    private val TAG = "MonitoringA11yService"
    private val NOTIFICATION_CHANNEL_ID = "doom_scroll_killer_channel"
    private val NOTIFICATION_ID = 1

    private val TARGET_PACKAGE = "com.instagram.android"

    // System packages to ignore (these don't count as leaving the target packages)
    // Dictionary: packageName -> list of class names to ignore
    // Empty list means the entire package is ignored
    // Non-empty list means only that package is ignored when the class name is in the list
    private val SYSTEM_PACKAGES: Map<String, List<String>> = mapOf(
        "com.android.systemui" to emptyList(),  // Ignore entire Status Bar package
        "com.samsung.android.honeyboard" to emptyList(),  // Ignore entire Samsung Keyboard package
        "com.sec.android.app.launcher" to listOf("com.sec.android.app.launcher.Launcher"),  // Stop monitoring if Samsung Launcher is shown, but only when the home screen is launched
        "com.android.intentresolver" to emptyList() // Ignore Android's "Complete action using" dialog
    )

    private var countDownTimer: CountDownTimer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var notificationManager: NotificationManager? = null

    // Monitoring duration in milliseconds (3 minutes = 180000ms, adjust for testing)
    private val MONITORING_DURATION_MS: Long = 180000

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        _createNotificationChannel()
        _showBaseNotification()
    }

    private fun _createNotificationChannel() {
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            "Doom Scroll Killer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Notifications for DoomScrollKiller app monitoring"
        }
        notificationManager?.createNotificationChannel(channel)
    }

    private fun _showBaseNotification() {
        val notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle("Doom Scroll Killer")
            .setContentText("Monitoring listening")
            .setSmallIcon(R.drawable.ic_notification_idle)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun _updateNotificationWithTimer(timeRemaining: Long) {
        val minutes = timeRemaining / 60000
        val seconds = (timeRemaining % 60000) / 1000
        val timeText = "$minutes:${String.format("%02d", seconds)}"
        val remainingPercentage = (timeRemaining * 100) / MONITORING_DURATION_MS;
        val icon = when {
            remainingPercentage > 75 -> R.drawable.ic_notification_full
            remainingPercentage > 50 -> R.drawable.ic_notification_three_quarters
            remainingPercentage > 25 -> R.drawable.ic_notification_half
            remainingPercentage > 10 -> R.drawable.ic_notification_quarter
            else -> R.drawable.ic_notification_almost
        }

        val notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle("Doom Scroll Killer - Monitoring Active")
            .setContentText("Time remaining: $timeText")
            .setSmallIcon(icon)
            .setOngoing(true)
            .setProgress(100, ((timeRemaining * 100) / MONITORING_DURATION_MS).toInt(), false)
            .build()

        notificationManager?.notify(NOTIFICATION_ID, notification)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) { return; }

        val packageName = event.packageName?.toString() ?: "Unknown"
        val className = event.className?.toString() ?: "Unknown"

        Log.d(TAG, "App switched: $packageName - $className")

        // Ignore system UI packages (status bar, notifications, etc.)
        if (_shouldIgnorePackage(packageName, className)) {
            return
        }

        if (packageName != TARGET_PACKAGE) {
            _stopCurrentMonitoring()
            return
        }
        if (_isAlreadyMonitoring()){
            return;
        }
        _showToast("Instagram started")
        _startMonitoring()
    }

    override fun onInterrupt() {
        Log.d(TAG, "Accessibility service interrupted")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "Accessibility service connected")
        _showToast("DoomScrollKiller monitoring connected")
        // Configure the accessibility service
        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            notificationTimeout = 100
        }
        serviceInfo = info
    }

    private fun _isAlreadyMonitoring(): Boolean {
        return countDownTimer != null
    }

    private fun _shouldIgnorePackage(packageName: String, className: String): Boolean {
        // Check if package is in the ignore list
        val classNames = SYSTEM_PACKAGES[packageName] ?: return false

        // If class list is empty, ignore entire package (don't stop monitoring)
        if (classNames.isEmpty()) {
            return true
        }

        // If class list is not empty, ignore only if class name is NOT in the list
        // (i.e., stop monitoring if class name IS in the list)
        return !classNames.contains(className)
    }
    private fun _startMonitoring() {
        if (_isAlreadyMonitoring()) {
            Log.d(TAG, "Monitoring timer already running, just keep it running")
            return;
        }
        Log.d(TAG, "Starting monitoring timer for ${MONITORING_DURATION_MS / 1000} seconds")

        // Cancel any existing timer
        countDownTimer?.cancel()

        // Use the configurable MONITORING_DURATION_MS variable
        countDownTimer = object : CountDownTimer(MONITORING_DURATION_MS, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val minutesRemaining = millisUntilFinished / 60000
                val secondsRemaining = (millisUntilFinished % 60000) / 1000
                Log.d(TAG, "Time remaining: $minutesRemaining:${String.format("%02d", secondsRemaining)}")
                _updateNotificationWithTimer(millisUntilFinished)
            }

            override fun onFinish() {
                Log.d(TAG, "Timer finished - launching home screen")
                _showToast("Time's up!")
                _launchHomeScreen()
                _showBaseNotification()
            }
        }
        countDownTimer?.start()
    }

    private fun _stopCurrentMonitoring() {
        if (countDownTimer == null) { return; }
        Log.d(TAG, "Stopping current monitoring timer")
        countDownTimer?.cancel()
        countDownTimer = null
        _showBaseNotification()
    }

    private fun _launchHomeScreen() {
        try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error launching home screen", e)
        }
    }

    private fun _showToast(message: String) {
        handler.post {
            val context = DoomScrollKillerApp.getAppContext() ?: this@MonitoringAccessibilityService
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
}


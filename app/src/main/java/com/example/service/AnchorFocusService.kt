package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AnchorPrefsRepository
import com.example.ui.model.formatTimerMmSs

/**
 * Android 16-ready specialUse foreground service keeping Anchor alive during
 * an active Ulysses Pact countdown or enabled Attention Rhythm window.
 */
class AnchorFocusService : Service() {

    private lateinit var prefsRepository: AnchorPrefsRepository
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeMode: String = MODE_ULYSSES
    private var rhythmTitle: String = "Attention Rhythm"
    private var isForegroundStarted = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            prefsRepository.reloadFromPrefs()
            val shouldStayAlive = when (activeMode) {
                MODE_ULYSSES -> prefsRepository.isUlyssesPactTimerActiveNow()
                MODE_RHYTHM -> hasAnyActiveEnabledRhythm()
                else -> false
            }

            if (!shouldStayAlive) {
                stopForegroundSafely()
                stopSelf()
                return
            }

            updateNotification()
            val nextDelay = if (activeMode == MODE_ULYSSES) 1_000L else 30_000L
            mainHandler.postDelayed(this, nextDelay)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefsRepository = AnchorPrefsRepository(applicationContext)
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_ULYSSES
        if (action == ACTION_STOP) {
            mainHandler.removeCallbacks(tickRunnable)
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        prefsRepository.reloadFromPrefs()
        activeMode = if (action == ACTION_START_RHYTHM) MODE_RHYTHM else MODE_ULYSSES
        rhythmTitle = intent?.getStringExtra(EXTRA_RHYTHM_TITLE).orEmpty().ifBlank { "Attention Rhythm" }

        val notification = buildNotification()
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isForegroundStarted = true
            true
        }.getOrDefault(false)

        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }

        mainHandler.removeCallbacks(tickRunnable)
        val firstDelay = if (activeMode == MODE_ULYSSES) 1_000L else 30_000L
        mainHandler.postDelayed(tickRunnable, firstDelay)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(tickRunnable)
        stopForegroundSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopForegroundSafely() {
        if (!isForegroundStarted) return
        isForegroundStarted = false
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun hasAnyActiveEnabledRhythm(): Boolean {
        val nowMs = System.currentTimeMillis()
        val rhythms = prefsRepository.state.value.rhythms
        return rhythms.any { rhythm ->
            rhythm.isEnabled && prefsRepository.findActiveRhythmForApp(
                appLabel = rhythm.blockedApps.firstOrNull().orEmpty(),
                packageName = "",
                nowMs = nowMs,
            ) != null
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Calm live timer while a Ulysses Pact or Attention Rhythm is active."
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.notify(NOTIFICATION_ID, buildNotification()) }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val contentIntent = PendingIntent.getActivity(this, 0, openIntent, pendingFlags)

        val (title, body) = if (activeMode == MODE_ULYSSES) {
            val remSec = prefsRepository.remainingTimerSecondsNow()
            "Ulysses Pact active · ${formatTimerMmSs(remSec)}" to
                "Holding your focus boundary until the countdown finishes."
        } else {
            val active = prefsRepository.state.value.rhythms.firstOrNull { rhythm ->
                rhythm.isEnabled && prefsRepository.findActiveRhythmForApp(
                    appLabel = rhythm.blockedApps.firstOrNull().orEmpty(),
                    packageName = "",
                ) != null
            }
            val remSec = active?.let { prefsRepository.remainingRhythmSeconds(it) } ?: 0
            val label = active?.title ?: rhythmTitle
            if (remSec > 0) {
                "$label active · ${formatTimerMmSs(remSec)}" to
                    "Scheduled distraction boundary is currently active."
            } else {
                "$label active" to "Scheduled distraction boundary is currently active."
            }
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "anchor_focus_service"
        private const val CHANNEL_NAME = "Focus Session Timer"
        private const val NOTIFICATION_ID = 4601

        private const val ACTION_START_ULYSSES = "com.example.action.START_ULYSSES"
        private const val ACTION_START_RHYTHM = "com.example.action.START_RHYTHM"
        private const val ACTION_STOP = "com.example.action.STOP_FOCUS_SERVICE"
        private const val EXTRA_RHYTHM_TITLE = "extra_rhythm_title"

        private const val MODE_ULYSSES = "ulysses"
        private const val MODE_RHYTHM = "rhythm"

        fun startForUlyssesSession(context: Context) {
            val intent = Intent(context, AnchorFocusService::class.java).apply {
                action = ACTION_START_ULYSSES
            }
            runCatching { ContextCompat.startForegroundService(context.applicationContext, intent) }
        }

        fun startForRhythm(context: Context, title: String) {
            val intent = Intent(context, AnchorFocusService::class.java).apply {
                action = ACTION_START_RHYTHM
                putExtra(EXTRA_RHYTHM_TITLE, title)
            }
            runCatching { ContextCompat.startForegroundService(context.applicationContext, intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AnchorFocusService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.applicationContext.stopService(intent) }
        }
    }
}

package com.example.service

import android.app.Notification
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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AnchorPrefsRepository
import com.example.data.local.UlyssesFrictionLevel
import com.example.notifications.DoomscrollNotifier
import com.example.ui.model.formatTimerMmSs
import com.example.widget.AnchorWidgetProvider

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

    private var tickCount = 0

    private val tickRunnable = object : Runnable {
        override fun run() {
            prefsRepository.reloadFromPrefs()
            val shouldStayAlive = when (activeMode) {
                MODE_ULYSSES -> prefsRepository.isFocusTimerRunningNow()
                MODE_RHYTHM -> hasAnyActiveEnabledRhythm()
                else -> false
            }

            if (!shouldStayAlive) {
                stopForegroundSafely()
                DoomscrollNotifier.cancelLiveSessionNotification(applicationContext)
                AnchorWidgetProvider.refreshAllWidgets(applicationContext)
                AnchorQuickTileService.requestTileSync(applicationContext)
                stopSelf()
                return
            }

            updateNotification()
            tickCount += 1
            if (tickCount % 15 == 0) {
                AnchorWidgetProvider.refreshAllWidgets(applicationContext)
                AnchorQuickTileService.requestTileSync(applicationContext)
            }
            val nextDelay = if (activeMode == MODE_ULYSSES) 1_000L else 30_000L
            mainHandler.postDelayed(this, nextDelay)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefsRepository = AnchorPrefsRepository(applicationContext)
        DoomscrollNotifier.ensureChannels(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP) {
            mainHandler.removeCallbacks(tickRunnable)
            stopForegroundSafely()
            DoomscrollNotifier.cancelLiveSessionNotification(applicationContext)
            stopSelf()
            return START_NOT_STICKY
        }

        prefsRepository.reloadFromPrefs()
        when (action) {
            ACTION_START_RHYTHM -> {
                activeMode = MODE_RHYTHM
                rhythmTitle = intent.getStringExtra(EXTRA_RHYTHM_TITLE).orEmpty().ifBlank { "Attention Rhythm" }
            }
            ACTION_START_ULYSSES -> {
                activeMode = MODE_ULYSSES
            }
            else -> {
                // Sticky restart after process death / swipe from recents
                when {
                    prefsRepository.isFocusTimerRunningNow() -> {
                        activeMode = MODE_ULYSSES
                    }
                    hasAnyActiveEnabledRhythm() -> {
                        activeMode = MODE_RHYTHM
                        rhythmTitle = prefsRepository.findAnyActiveRhythmNow()?.title ?: "Attention Rhythm"
                    }
                    else -> {
                        stopForegroundSafely()
                        DoomscrollNotifier.cancelLiveSessionNotification(applicationContext)
                        stopSelf()
                        return START_NOT_STICKY
                    }
                }
            }
        }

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
        tickCount = 0
        AnchorWidgetProvider.refreshAllWidgets(applicationContext)
        AnchorQuickTileService.requestTileSync(applicationContext)
        val firstDelay = if (activeMode == MODE_ULYSSES) 1_000L else 30_000L
        mainHandler.postDelayed(tickRunnable, firstDelay)
        return START_STICKY
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(tickRunnable)
        stopForegroundSafely()
        DoomscrollNotifier.cancelLiveSessionNotification(applicationContext)
        AnchorWidgetProvider.refreshAllWidgets(applicationContext)
        AnchorQuickTileService.requestTileSync(applicationContext)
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

    private fun updateNotification() {
        if (!DoomscrollNotifier.hasNotificationPermission(applicationContext)) return
        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(
                DoomscrollNotifier.LIVE_SESSION_NOTIFICATION_ID,
                buildNotification(),
            )
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val contentIntent = PendingIntent.getActivity(this, 0, openIntent, pendingFlags)

        val (title, body) = if (activeMode == MODE_ULYSSES) {
            val remSec = prefsRepository.remainingTimerSecondsNow()
            val state = prefsRepository.state.value
            val modeLabel = if (state.ulyssesPactEnabled) {
                when (state.ulyssesFrictionLevel) {
                    UlyssesFrictionLevel.MINDFUL -> "Mindful Pact"
                    UlyssesFrictionLevel.STRICT -> "Strict Pact"
                    UlyssesFrictionLevel.IRONCLAD -> "Ironclad Pact"
                }
            } else {
                "Standard Focus"
            }
            "Anchor Active • $modeLabel" to
                "${formatTimerMmSs(remSec)} remaining · Tap to return to Anchor"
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
                "Anchor Active • $label" to
                    "${formatTimerMmSs(remSec)} remaining · Scheduled boundary active"
            } else {
                "Anchor Active • $label" to "Scheduled distraction boundary is currently active."
            }
        }

        return NotificationCompat.Builder(this, DoomscrollNotifier.LIVE_SESSION_CHANNEL_ID)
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
        private const val NOTIFICATION_ID = DoomscrollNotifier.LIVE_SESSION_NOTIFICATION_ID

        private const val ACTION_START_ULYSSES = "com.example.action.START_ULYSSES"
        private const val ACTION_START_RHYTHM = "com.example.action.START_RHYTHM"
        private const val ACTION_STOP = "com.example.action.STOP_FOCUS_SERVICE"
        private const val EXTRA_RHYTHM_TITLE = "extra_rhythm_title"

        private const val MODE_ULYSSES = "ulysses"
        private const val MODE_RHYTHM = "rhythm"

        fun startForUlyssesSession(context: Context) {
            DoomscrollNotifier.ensureChannels(context.applicationContext)
            val intent = Intent(context, AnchorFocusService::class.java).apply {
                action = ACTION_START_ULYSSES
            }
            runCatching { ContextCompat.startForegroundService(context.applicationContext, intent) }
        }

        fun startForRhythm(context: Context, title: String) {
            DoomscrollNotifier.ensureChannels(context.applicationContext)
            val intent = Intent(context, AnchorFocusService::class.java).apply {
                action = ACTION_START_RHYTHM
                putExtra(EXTRA_RHYTHM_TITLE, title)
            }
            runCatching { ContextCompat.startForegroundService(context.applicationContext, intent) }
        }

        fun stop(context: Context) {
            DoomscrollNotifier.cancelLiveSessionNotification(context.applicationContext)
            val intent = Intent(context, AnchorFocusService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.applicationContext.stopService(intent) }
        }
    }
}

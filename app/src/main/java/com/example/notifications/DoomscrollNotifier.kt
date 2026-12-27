package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object DoomscrollNotifier {
    const val LIVE_SESSION_CHANNEL_ID = "anchor_live_session"
    private const val LIVE_SESSION_CHANNEL_NAME = "Live Focus Session"

    const val MINDFUL_ALERTS_CHANNEL_ID = "anchor_mindful_alerts"
    private const val MINDFUL_ALERTS_CHANNEL_NAME = "Mindful Alerts & Reminders"

    const val LIVE_SESSION_NOTIFICATION_ID = 4601
    private const val CHECK_IN_NOTIFICATION_ID = 4501
    private const val PASS_REMINDER_NOTIFICATION_ID = 4502
    private const val SESSION_COMPLETE_NOTIFICATION_ID = 4503
    private const val PRE_RHYTHM_NOTIFICATION_ID = 4504
    private const val SUNDAY_DIGEST_NOTIFICATION_ID = 4505

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val liveSessionChannel = NotificationChannel(
                LIVE_SESSION_CHANNEL_ID,
                LIVE_SESSION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Silent ongoing timer updates while an Anchor focus session is active."
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }

            val mindfulAlertsChannel = NotificationChannel(
                MINDFUL_ALERTS_CHANNEL_ID,
                MINDFUL_ALERTS_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Heads-up alerts for 1-minute Mindful Pass warnings, 45m check-ins, and completed focus sessions."
                enableVibration(true)
            }

            nm.createNotificationChannel(liveSessionChannel)
            nm.createNotificationChannel(mindfulAlertsChannel)
        }
    }

    fun ensureChannel(context: Context) {
        ensureChannels(context)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        }.getOrDefault(false)
    }

    fun cancelLiveSessionNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(LIVE_SESSION_NOTIFICATION_ID)
        }
    }

    fun sendGentleCheckIn(context: Context, appName: String, continuousMinutes: Int = 45): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val notification = NotificationCompat.Builder(context, MINDFUL_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Pause for a quick intention check")
            .setContentText("You've spent ${continuousMinutes}m in $appName. Ready to step back and breathe?")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "You've been scrolling $appName for $continuousMinutes uninterrupted minutes. Take one slow breath and decide if you want to stay or return to your focus goal.",
                ),
            )
            .setContentIntent(buildMainActivityPendingIntent(context, requestCode = 4501))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(CHECK_IN_NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun sendMindfulPassOneMinuteWarning(context: Context, intention: String): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val cleanIntention = intention.trim().ifBlank { "Complete your mindful task" }
        val bodyText = "Stated intention: \"$cleanIntention\""

        val notification = NotificationCompat.Builder(context, MINDFUL_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("1 Minute Left on Your Mindful Pass")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setContentIntent(buildMainActivityPendingIntent(context, requestCode = 4502))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(PASS_REMINDER_NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun sendSessionCompleteAlert(
        context: Context,
        durationMinutes: Int,
        xpAwarded: Int = 25,
        wasUlyssesPact: Boolean = false,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val title = "${durationMinutes}m Anchor Session Complete"
        val body = if (wasUlyssesPact) {
            "Ulysses Pact held · +$xpAwarded Clarity XP earned. Take a calm reset."
        } else {
            "+$xpAwarded Clarity XP earned. Rest your focus before moving on."
        }

        val notification = NotificationCompat.Builder(context, MINDFUL_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(buildMainActivityPendingIntent(context, requestCode = 4503))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(SESSION_COMPLETE_NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun sendPreRhythmWarningNotification(
        context: Context,
        rhythmTitle: String,
        rhythmId: String = "",
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val cleanTitle = rhythmTitle.trim().ifBlank { "Attention Rhythm" }
        val body = "Take a slow breath and wrap up open tabs before your boundary activates in 5 minutes."
        val notifId = PRE_RHYTHM_NOTIFICATION_ID + (rhythmId.hashCode() and 0x7F)

        val notification = NotificationCompat.Builder(context, MINDFUL_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$cleanTitle starts in 5 minutes")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(buildMainActivityPendingIntent(context, requestCode = 4504))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        }.getOrDefault(false)
    }

    fun sendWeeklySundayDigestNotification(
        context: Context,
        hoursReclaimedLabel: String,
        topDriver: String,
        focusIntegrityScore: Int,
        consistencyTierTitle: String,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val cleanDriver = topDriver.trim().ifBlank { "Habit Loop" }
        val body = "$hoursReclaimedLabel reclaimed · Top trigger: $cleanDriver · Focus Integrity: $focusIntegrityScore ($consistencyTierTitle)."

        val notification = NotificationCompat.Builder(context, MINDFUL_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Sunday Reflection Digest")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(buildMainActivityPendingIntent(context, requestCode = 4505))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(SUNDAY_DIGEST_NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    private fun buildMainActivityPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(context, requestCode, openIntent, flags)
    }
}

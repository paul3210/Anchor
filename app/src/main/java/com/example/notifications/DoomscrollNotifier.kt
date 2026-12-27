package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

object DoomscrollNotifier {
    private const val CHANNEL_ID = "anchor_doomscroll_interrupter"
    private const val CHANNEL_NAME = "Mindful Check-Ins"
    private const val PASS_REMINDER_CHANNEL_ID = "anchor_mindful_pass_alerts"
    private const val PASS_REMINDER_CHANNEL_NAME = "Mindful Pass Reminders"
    private const val NOTIFICATION_ID = 4501
    private const val PASS_REMINDER_NOTIFICATION_ID = 4502

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val checkInChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Gentle reminders after 45 minutes of uninterrupted scrolling."
            }
            val passReminderChannel = NotificationChannel(
                PASS_REMINDER_CHANNEL_ID,
                PASS_REMINDER_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Calm 1-minute heads-up warnings before a Mindful Pass expires."
            }
            nm.createNotificationChannel(checkInChannel)
            nm.createNotificationChannel(passReminderChannel)
        }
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

    fun sendGentleCheckIn(context: Context, appName: String, continuousMinutes: Int = 45): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Pause for a quick intention check")
            .setContentText("You've spent ${continuousMinutes}m in $appName. Ready to step back and breathe?")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "You've been scrolling $appName for $continuousMinutes uninterrupted minutes. Take one slow breath and decide if you want to stay or return to your focus goal.",
                ),
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }

    fun sendMindfulPassOneMinuteWarning(context: Context, intention: String): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val cleanIntention = intention.trim().ifBlank { "Complete your mindful task" }
        val bodyText = "Stated intention: \"$cleanIntention\""

        val notification = NotificationCompat.Builder(context, PASS_REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("1 Minute Left on Your Mindful Pass")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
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
}

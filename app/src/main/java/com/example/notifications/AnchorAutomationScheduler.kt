package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.local.AnchorPrefsRepository
import com.example.data.local.AttentionRhythmItem
import java.util.Calendar

object AnchorAutomationScheduler {

    private const val PRE_RHYTHM_REQUEST_CODE = 8201
    private const val SUNDAY_DIGEST_REQUEST_CODE = 8202

    fun syncSchedules(context: Context) {
        val appContext = context.applicationContext
        val repo = AnchorPrefsRepository(appContext)
        val state = repo.state.value

        syncPreRhythmWarning(
            context = appContext,
            enabled = state.preRhythmWarningEnabled,
            rhythms = state.rhythms,
        )
        syncSundayDigest(
            context = appContext,
            enabled = state.sundayDigestEnabled,
        )
    }

    private fun syncPreRhythmWarning(
        context: Context,
        enabled: Boolean,
        rhythms: List<AttentionRhythmItem>,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val existingIntent = buildPreRhythmPendingIntent(
            context = context,
            rhythmId = "",
            rhythmTitle = "",
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!enabled) {
            if (existingIntent != null) {
                alarmManager.cancel(existingIntent)
                existingIntent.cancel()
            }
            return
        }

        val nextWarning = findNextPreRhythmWarning(rhythms, nowMs)
        if (nextWarning == null) {
            if (existingIntent != null) {
                alarmManager.cancel(existingIntent)
                existingIntent.cancel()
            }
            return
        }

        val (triggerAtMs, rhythm) = nextWarning
        val pendingIntent = buildPreRhythmPendingIntent(
            context = context,
            rhythmId = rhythm.id,
            rhythmTitle = rhythm.title,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return

        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    private fun syncSundayDigest(
        context: Context,
        enabled: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val existingIntent = buildSundayDigestPendingIntent(
            context = context,
            flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!enabled) {
            if (existingIntent != null) {
                alarmManager.cancel(existingIntent)
                existingIntent.cancel()
            }
            return
        }

        val triggerAtMs = nextSundayEveningEpochMs(nowMs)
        val pendingIntent = buildSundayDigestPendingIntent(
            context = context,
            flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return

        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    fun findNextPreRhythmWarning(
        rhythms: List<AttentionRhythmItem>,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<Long, AttentionRhythmItem>? {
        val enabledRhythms = rhythms.filter { it.isEnabled && it.daysActive.isNotEmpty() }
        if (enabledRhythms.isEmpty()) return null

        var bestTriggerMs: Long? = null
        var bestRhythm: AttentionRhythmItem? = null

        val cal = Calendar.getInstance()
        for (rhythm in enabledRhythms) {
            for (dayOffset in 0..7) {
                cal.timeInMillis = nowMs
                cal.add(Calendar.DAY_OF_YEAR, dayOffset)
                val dayIndex = when (cal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> 0
                    Calendar.TUESDAY -> 1
                    Calendar.WEDNESDAY -> 2
                    Calendar.THURSDAY -> 3
                    Calendar.FRIDAY -> 4
                    Calendar.SATURDAY -> 5
                    else -> 6
                }
                if (dayIndex !in rhythm.daysActive) continue

                cal.set(Calendar.HOUR_OF_DAY, rhythm.startHour)
                cal.set(Calendar.MINUTE, rhythm.startMinute)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)

                val warningMs = cal.timeInMillis - 5L * 60_000L
                if (warningMs > nowMs + 5_000L) {
                    if (bestTriggerMs == null || warningMs < bestTriggerMs) {
                        bestTriggerMs = warningMs
                        bestRhythm = rhythm
                    }
                    break
                }
            }
        }
        return if (bestTriggerMs != null && bestRhythm != null) {
            bestTriggerMs to bestRhythm
        } else {
            null
        }
    }

    fun nextSundayEveningEpochMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY || cal.timeInMillis <= nowMs + 5_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun buildPreRhythmPendingIntent(
        context: Context,
        rhythmId: String,
        rhythmTitle: String,
        flags: Int,
    ): PendingIntent? {
        val intent = Intent(context, AnchorAlarmReceiver::class.java).apply {
            action = AnchorAlarmReceiver.ACTION_PRE_RHYTHM_WARNING
            putExtra(AnchorAlarmReceiver.EXTRA_RHYTHM_ID, rhythmId)
            putExtra(AnchorAlarmReceiver.EXTRA_RHYTHM_TITLE, rhythmTitle)
        }
        return PendingIntent.getBroadcast(context, PRE_RHYTHM_REQUEST_CODE, intent, flags)
    }

    private fun buildSundayDigestPendingIntent(
        context: Context,
        flags: Int,
    ): PendingIntent? {
        val intent = Intent(context, AnchorAlarmReceiver::class.java).apply {
            action = AnchorAlarmReceiver.ACTION_SUNDAY_DIGEST
        }
        return PendingIntent.getBroadcast(context, SUNDAY_DIGEST_REQUEST_CODE, intent, flags)
    }
}

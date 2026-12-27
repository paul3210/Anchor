package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AnchorPrefsRepository
import com.example.ui.model.formatBudgetDuration

class AnchorAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val repo = AnchorPrefsRepository(appContext)
        val state = repo.state.value

        when (intent?.action) {
            ACTION_PRE_RHYTHM_WARNING -> {
                if (state.preRhythmWarningEnabled) {
                    val rhythmId = intent.getStringExtra(EXTRA_RHYTHM_ID).orEmpty()
                    val rhythmTitle = intent.getStringExtra(EXTRA_RHYTHM_TITLE).orEmpty()
                        .ifBlank { "Attention Rhythm" }
                    val matching = state.rhythms.firstOrNull { it.id == rhythmId }
                    if (matching == null || (matching.isEnabled && !matching.isSnoozedNow())) {
                        DoomscrollNotifier.sendPreRhythmWarningNotification(
                            context = appContext,
                            rhythmTitle = rhythmTitle,
                            rhythmId = rhythmId,
                        )
                    }
                }
                AnchorAutomationScheduler.syncSchedules(appContext)
            }

            ACTION_SUNDAY_DIGEST -> {
                if (state.sundayDigestEnabled) {
                    sendDigestNow(appContext, repo)
                }
                AnchorAutomationScheduler.syncSchedules(appContext)
            }
        }
    }

    companion object {
        const val ACTION_PRE_RHYTHM_WARNING = "com.example.action.PRE_RHYTHM_WARNING"
        const val ACTION_SUNDAY_DIGEST = "com.example.action.SUNDAY_REFLECTION_DIGEST"
        const val EXTRA_RHYTHM_ID = "extra_rhythm_id"
        const val EXTRA_RHYTHM_TITLE = "extra_rhythm_title"

        fun sendDigestNow(
            context: Context,
            repo: AnchorPrefsRepository = AnchorPrefsRepository(context.applicationContext),
        ): Boolean {
            val state = repo.state.value
            val savedMinutes = state.estimatedTimeSavedMinutes
            val hoursLabel = formatBudgetDuration(savedMinutes)
            val topDriver = state.triggerCounts.entries
                .maxByOrNull { it.value }
                ?.key
                ?: state.activeTriggerTag.ifBlank { "Habit Loop" }
            return DoomscrollNotifier.sendWeeklySundayDigestNotification(
                context = context.applicationContext,
                hoursReclaimedLabel = hoursLabel,
                topDriver = topDriver,
                focusIntegrityScore = state.consistencyScore,
                consistencyTierTitle = state.consistencyTier.title,
            )
        }
    }
}

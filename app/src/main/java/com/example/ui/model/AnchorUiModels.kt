package com.example.ui.model

import androidx.annotation.StringRes
import com.example.R

enum class ImpulseTriggerOption(
    val storageKey: String,
    @param:StringRes val labelRes: Int,
) {
    BOREDOM("Boredom & Waiting", R.string.trigger_boredom),
    STRESS("Stress / Avoidance", R.string.trigger_stress),
    HABIT("Habit Loop", R.string.trigger_habit),
    FOMO("FOMO / Notifications", R.string.trigger_fomo),
}

fun formatBudgetDuration(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours == 0 -> "${minutes}m"
        minutes == 0 -> "${hours}h"
        else -> "${hours}h ${minutes}m"
    }
}

fun formatTimerMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}

package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String,
    val durationMinutes: Int,
    val completedMinutes: Int,
    val startedAtEpochMs: Long,
    val completedAtEpochMs: Long? = null,
    val status: String = STATUS_COMPLETED,
    val clarityXpAwarded: Int = 0,
) {
    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_CANCELLED = "CANCELLED"
    }
}

@Entity(tableName = "attention_rhythms")
data class AttentionRhythmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val scheduleLabel: String,
    val frictionType: String,
    val isEnabled: Boolean = true,
) {
    companion object {
        const val FRICTION_BREATH_PAUSE = "BREATH_PAUSE"
        const val FRICTION_INTENTION_NOTE = "INTENTION_NOTE"
        const val FRICTION_ULYSSES_LOCK = "ULYSSES_LOCK"
    }
}

@Entity(tableName = "impulse_gateways")
data class ImpulseGatewayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,
    val displayName: String,
    val category: String,
    val frictionSeconds: Int = 10,
    val dailyAllowanceMinutes: Int = 30,
    val usedTodayMinutes: Int = 0,
    val isProtected: Boolean = false,
    val isFreeTierSlot: Boolean = false,
    val lastTriggeredEpochMs: Long? = null,
) {
    companion object {
        const val FREE_TIER_CAP = 3
    }
}

@Entity(tableName = "trigger_logs")
data class TriggerLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val triggerType: String,
    val gatewayAppName: String,
    val pausedBeforeOpen: Boolean,
    val intensityLevel: Int,
    val reflectionNote: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_progress")
data class UserProgressEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val focusIntegrityStreak: Int = 0,
    val longestStreak: Int = 0,
    val clarityXp: Int = 0,
    val weeklyStreakShieldsUsed: Int = 0,
    val weeklyStreakShieldsTotal: Int = 2,
    val isProSubscriber: Boolean = false,
    val lastActiveEpochMs: Long = System.currentTimeMillis(),
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

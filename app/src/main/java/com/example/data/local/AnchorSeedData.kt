package com.example.data.local

import com.example.data.local.entity.AttentionRhythmEntity
import com.example.data.local.entity.FocusSessionEntity
import com.example.data.local.entity.ImpulseGatewayEntity
import com.example.data.local.entity.TriggerLogEntity
import com.example.data.local.entity.UserProgressEntity

/**
 * Clean initial preview data seeded once when the local Room database is first created.
 */
object AnchorSeedData {

    fun userProgress(nowMs: Long = System.currentTimeMillis()): UserProgressEntity =
        UserProgressEntity(
            id = UserProgressEntity.SINGLETON_ID,
            focusIntegrityStreak = 6,
            longestStreak = 14,
            clarityXp = 420,
            weeklyStreakShieldsUsed = 1,
            weeklyStreakShieldsTotal = 2,
            isProSubscriber = false,
            lastActiveEpochMs = nowMs,
        )

    fun impulseGateways(nowMs: Long = System.currentTimeMillis()): List<ImpulseGatewayEntity> = listOf(
        ImpulseGatewayEntity(
            packageName = "com.example.social.shortform",
            displayName = "Reels & Short Video",
            category = "Social Video",
            frictionSeconds = 12,
            dailyAllowanceMinutes = 25,
            usedTodayMinutes = 14,
            isProtected = true,
            isFreeTierSlot = true,
            lastTriggeredEpochMs = nowMs - 28 * 60_000L,
        ),
        ImpulseGatewayEntity(
            packageName = "com.example.social.feed",
            displayName = "Social Feed",
            category = "Social Media",
            frictionSeconds = 10,
            dailyAllowanceMinutes = 30,
            usedTodayMinutes = 18,
            isProtected = true,
            isFreeTierSlot = true,
            lastTriggeredEpochMs = nowMs - 75 * 60_000L,
        ),
        ImpulseGatewayEntity(
            packageName = "com.example.news.stream",
            displayName = "Breaking News Stream",
            category = "News & Alerts",
            frictionSeconds = 10,
            dailyAllowanceMinutes = 20,
            usedTodayMinutes = 9,
            isProtected = true,
            isFreeTierSlot = true,
            lastTriggeredEpochMs = nowMs - 140 * 60_000L,
        ),
        ImpulseGatewayEntity(
            packageName = "com.example.video.longform",
            displayName = "Video Streaming",
            category = "Entertainment",
            frictionSeconds = 8,
            dailyAllowanceMinutes = 40,
            usedTodayMinutes = 22,
            isProtected = false,
            isFreeTierSlot = false,
            lastTriggeredEpochMs = nowMs - 210 * 60_000L,
        ),
    )

    fun attentionRhythms(): List<AttentionRhythmEntity> = listOf(
        AttentionRhythmEntity(
            name = "Morning Deep Work",
            description = "Shield high-dopamine apps during your peak prefrontal clarity window.",
            startHour = 8,
            startMinute = 30,
            endHour = 11,
            endMinute = 30,
            scheduleLabel = "Mon–Fri",
            frictionType = AttentionRhythmEntity.FRICTION_ULYSSES_LOCK,
            isEnabled = true,
        ),
        AttentionRhythmEntity(
            name = "Midday Breath Reset",
            description = "A calm 10-second breathing pause before opening social feeds after lunch.",
            startHour = 13,
            startMinute = 0,
            endHour = 14,
            endMinute = 0,
            scheduleLabel = "Daily",
            frictionType = AttentionRhythmEntity.FRICTION_BREATH_PAUSE,
            isEnabled = true,
        ),
        AttentionRhythmEntity(
            name = "Evening Wind-Down",
            description = "Protect melatonin onset with gentle intention notes before evening scrolls.",
            startHour = 21,
            startMinute = 30,
            endHour = 23,
            endMinute = 30,
            scheduleLabel = "Daily",
            frictionType = AttentionRhythmEntity.FRICTION_INTENTION_NOTE,
            isEnabled = true,
        ),
    )

    fun focusSessions(nowMs: Long = System.currentTimeMillis()): List<FocusSessionEntity> {
        val hour = 3_600_000L
        return listOf(
            FocusSessionEntity(
                title = "Deep Reading & Notes",
                category = "Deep Work",
                durationMinutes = 45,
                completedMinutes = 45,
                startedAtEpochMs = nowMs - 3 * hour,
                completedAtEpochMs = nowMs - 2 * hour - 15 * 60_000L,
                status = FocusSessionEntity.STATUS_COMPLETED,
                clarityXpAwarded = 45,
            ),
            FocusSessionEntity(
                title = "Morning Strategy Block",
                category = "Creative Flow",
                durationMinutes = 25,
                completedMinutes = 25,
                startedAtEpochMs = nowMs - 22 * hour,
                completedAtEpochMs = nowMs - 21 * hour - 35 * 60_000L,
                status = FocusSessionEntity.STATUS_COMPLETED,
                clarityXpAwarded = 25,
            ),
            FocusSessionEntity(
                title = "Screen-Free Evening Walk",
                category = "Recovery",
                durationMinutes = 30,
                completedMinutes = 30,
                startedAtEpochMs = nowMs - 28 * hour,
                completedAtEpochMs = nowMs - 27 * hour - 30 * 60_000L,
                status = FocusSessionEntity.STATUS_COMPLETED,
                clarityXpAwarded = 30,
            ),
        )
    }

    fun triggerLogs(nowMs: Long = System.currentTimeMillis()): List<TriggerLogEntity> {
        val min = 60_000L
        return listOf(
            TriggerLogEntity(
                triggerType = "Boredom & Waiting",
                gatewayAppName = "Reels & Short Video",
                pausedBeforeOpen = true,
                intensityLevel = 3,
                reflectionNote = "Paused while waiting for coffee and closed without opening.",
                createdAtEpochMs = nowMs - 32 * min,
            ),
            TriggerLogEntity(
                triggerType = "Stress / Avoidance",
                gatewayAppName = "Social Feed",
                pausedBeforeOpen = true,
                intensityLevel = 4,
                reflectionNote = "Felt stuck on a difficult draft; stepped away for 2 minutes.",
                createdAtEpochMs = nowMs - 180 * min,
            ),
            TriggerLogEntity(
                triggerType = "Habit Loop",
                gatewayAppName = "Breaking News Stream",
                pausedBeforeOpen = false,
                intensityLevel = 2,
                reflectionNote = "Reflex check right after unlocking phone.",
                createdAtEpochMs = nowMs - 420 * min,
            ),
        )
    }
}

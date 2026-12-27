package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.random.Random

enum class UlyssesFrictionLevel(
    val storageKey: String,
    val label: String,
) {
    MINDFUL("MINDFUL", "Mindful"),
    STRICT("STRICT", "Strict"),
    IRONCLAD("IRONCLAD", "Ironclad");

    companion object {
        fun fromStorageKey(key: String?): UlyssesFrictionLevel =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: MINDFUL
    }
}

enum class ConsistencyTier(
    val title: String,
    val minScore: Int,
    val description: String,
) {
    DRIFTING("Drifting", 0, "Building the first pause between urge and habit."),
    GROUNDED("Grounded", 200, "Catching impulses before autopilot takes over."),
    STEADY_ANCHOR("Steady Anchor", 500, "Holding calm boundaries across daily cycles."),
    DEEP_WORK_PILLAR("Deep Work Pillar", 900, "Prefrontal focus and emotional clarity reinforced.");

    companion object {
        fun computeScore(streakDays: Int, clarityXp: Int): Int =
            clarityXp + (streakDays * 25)

        fun forStats(streakDays: Int, clarityXp: Int): ConsistencyTier {
            val score = computeScore(streakDays, clarityXp)
            return entries.lastOrNull { score >= it.minScore } ?: DRIFTING
        }

        fun nextAfter(tier: ConsistencyTier): ConsistencyTier? {
            val idx = entries.indexOf(tier)
            return entries.getOrNull(idx + 1)
        }

        fun progressTowardNext(streakDays: Int, clarityXp: Int): Float {
            val score = computeScore(streakDays, clarityXp)
            val current = forStats(streakDays, clarityXp)
            val next = nextAfter(current) ?: return 1f
            val span = (next.minScore - current.minScore).coerceAtLeast(1)
            return ((score - current.minScore).toFloat() / span.toFloat()).coerceIn(0.04f, 1f)
        }
    }
}

data class ImpulseGatewayItem(
    val id: String,
    val appName: String,
    val opensUsed: Int,
    val opensLimit: Int,
    val category: String = "Social",
    val resistedCount: Int = 0,
    val packageName: String = "",
    val activePassUntilMs: Long = 0L,
    val cooldownUntilMs: Long = 0L,
) {
    val isLimitReached: Boolean
        get() = opensUsed >= opensLimit

    fun hasActivePass(nowMs: Long = System.currentTimeMillis()): Boolean =
        activePassUntilMs > nowMs

    fun hasActiveCooldown(nowMs: Long = System.currentTimeMillis()): Boolean =
        cooldownUntilMs > nowMs && !hasActivePass(nowMs)
}

data class FocusSessionRecord(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    val isUlyssesPact: Boolean,
    val clarityXpAwarded: Int,
    val completedAtMs: Long,
)

data class CalmDigestAppCount(
    val appName: String,
    val count: Int,
)

data class CalmDigestSummary(
    val totalHeldCount: Int,
    val appCounts: List<CalmDigestAppCount>,
    val summaryText: String,
)

data class AttentionRhythmItem(
    val id: String,
    val title: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysActive: Set<Int>, // 0=Mon, 1=Tue, 2=Wed, 3=Thu, 4=Fri, 5=Sat, 6=Sun
    val blockedApps: List<String>,
    val frictionLevel: String, // FRICTION_BREATH or FRICTION_ULYSSES
    val neuroscienceTags: List<String>,
    val iconKey: String, // "sun", "bolt", "spa", "moon", "clock"
    val isEnabled: Boolean = true,
    val completedThisWeek: Int = 5,
    val targetThisWeek: Int = 6,
) {
    val timeWindowLabel: String
        get() = "${formatClock12h(startHour, startMinute)} - ${formatClock12h(endHour, endMinute)}"

    val daysLabel: String
        get() = when {
            daysActive.size == 7 -> "Daily"
            daysActive == setOf(0, 1, 2, 3, 4) -> "Mon\u2013Fri"
            daysActive == setOf(5, 6) -> "Weekends"
            daysActive.isEmpty() -> "No days"
            else -> {
                val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                daysActive.sorted().joinToString(", ") { names.getOrElse(it) { "" } }
            }
        }

    companion object {
        const val FRICTION_BREATH = "6s Breath Pause"
        const val FRICTION_ULYSSES = "Ulysses Pact Lock"

        fun formatClock12h(hour24: Int, minute: Int): String {
            val h = ((hour24 % 24) + 24) % 24
            val amPm = if (h < 12) "AM" else "PM"
            val hour12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            return "$hour12:%02d $amPm".format(minute.coerceIn(0, 59))
        }
    }
}

data class PsychologyBlueprint(
    val id: String,
    val title: String,
    val description: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val defaultDays: Set<Int>,
    val defaultApps: List<String>,
    val frictionLevel: String,
    val neuroscienceTags: List<String>,
    val iconKey: String,
) {
    val timeWindowLabel: String
        get() = "${AttentionRhythmItem.formatClock12h(startHour, startMinute)} - ${AttentionRhythmItem.formatClock12h(endHour, endMinute)}"

    fun toRhythmItem(idOverride: String = "rhythm_${System.currentTimeMillis()}"): AttentionRhythmItem =
        AttentionRhythmItem(
            id = idOverride,
            title = title,
            startHour = startHour,
            startMinute = startMinute,
            endHour = endHour,
            endMinute = endMinute,
            daysActive = defaultDays,
            blockedApps = defaultApps,
            frictionLevel = frictionLevel,
            neuroscienceTags = neuroscienceTags,
            iconKey = iconKey,
            isEnabled = true,
            completedThisWeek = 6,
            targetThisWeek = 7,
        )

    companion object {
        val ALL_APPS = listOf("YouTube", "Instagram", "TikTok", "X / Twitter", "Reddit", "News Feed")

        val catalog: List<PsychologyBlueprint> = listOf(
            PsychologyBlueprint(
                id = "bp_cortisol",
                title = "Cortisol Morning Shield",
                description = "Delays dopamine spikes before prefrontal cortex activation.",
                startHour = 7,
                startMinute = 0,
                endHour = 8,
                endMinute = 30,
                defaultDays = setOf(0, 1, 2, 3, 4, 5, 6),
                defaultApps = listOf("YouTube", "Instagram", "TikTok", "X / Twitter", "Reddit", "News Feed"),
                frictionLevel = AttentionRhythmItem.FRICTION_BREATH,
                neuroscienceTags = listOf("First 90 min", "Prevents early dopamine spike"),
                iconKey = "sun",
            ),
            PsychologyBlueprint(
                id = "bp_ultradian",
                title = "90-Minute Ultradian Sprint",
                description = "Matches the brain's natural high-frequency focus wave with Ulysses Pact friction.",
                startHour = 9,
                startMinute = 30,
                endHour = 11,
                endMinute = 0,
                defaultDays = setOf(0, 1, 2, 3, 4),
                defaultApps = listOf("YouTube", "Instagram", "TikTok", "X / Twitter"),
                frictionLevel = AttentionRhythmItem.FRICTION_ULYSSES,
                neuroscienceTags = listOf("Ultradian cycle", "Ulysses Pact friction"),
                iconKey = "bolt",
            ),
            PsychologyBlueprint(
                id = "bp_slump",
                title = "Afternoon Slump Guard",
                description = "Prevents midday fatigue escape browsing.",
                startHour = 14,
                startMinute = 30,
                endHour = 16,
                endMinute = 0,
                defaultDays = setOf(0, 1, 2, 3, 4),
                defaultApps = listOf("Instagram", "TikTok", "Reddit"),
                frictionLevel = AttentionRhythmItem.FRICTION_BREATH,
                neuroscienceTags = listOf("Adenosine dip", "Guards against escape scroll"),
                iconKey = "spa",
            ),
            PsychologyBlueprint(
                id = "bp_melatonin",
                title = "Melatonin Wind-Down",
                description = "Protects evening sleep architecture from cognitive arousal.",
                startHour = 22,
                startMinute = 0,
                endHour = 7,
                endMinute = 0,
                defaultDays = setOf(0, 1, 2, 3, 4, 5, 6),
                defaultApps = listOf("YouTube", "Instagram", "TikTok", "News Feed"),
                frictionLevel = AttentionRhythmItem.FRICTION_ULYSSES,
                neuroscienceTags = listOf("Circadian sync", "Protects REM & deep sleep"),
                iconKey = "moon",
            ),
        )
    }
}

data class AnchorInteractiveState(
    val focusIntegrityStreak: Int = 6,
    val clarityXp: Int = 420,
    val resistedImpulses: Int = 9,
    val mindfulPassesCount: Int = 4,
    val weeklyShieldsUsed: Int = 1,
    val weeklyShieldsTotal: Int = 2,
    val adRestoredShieldsThisWeek: Int = 0,
    val adRestoredShieldsWeekKey: String = currentWeekKey(),
    val isStreakBroken: Boolean = false,
    val isProUnlocked: Boolean = false,
    val ironcladModeEnabled: Boolean = false,
    val ulyssesFrictionLevel: UlyssesFrictionLevel = UlyssesFrictionLevel.MINDFUL,
    val selectedPresetMinutes: Int = 25,
    val customDurationMinutes: Int = 60,
    val isCustomPresetSelected: Boolean = false,
    val ulyssesPactEnabled: Boolean = false,
    val budgetUsedMinutes: Int = 41,
    val activeTriggerTag: String = "",
    val triggerCounts: Map<String, Int> = defaultTriggerCounts(),
    val gateways: List<ImpulseGatewayItem> = defaultGateways(),
    val recentSessions: List<FocusSessionRecord> = defaultSessions(),
    val rhythms: List<AttentionRhythmItem> = defaultRhythms(),
    val guestFocusId: String = "ANC-4829",
    val displayName: String = "Focused Mind",
    val isGoogleLinked: Boolean = false,
    val linkedGoogleName: String = "",
    val linkedGoogleEmail: String = "",
    val partnerInviteCount: Int = 0,
) {
    val consistencyTier: ConsistencyTier
        get() = ConsistencyTier.forStats(focusIntegrityStreak, clarityXp)

    val nextConsistencyTier: ConsistencyTier?
        get() = ConsistencyTier.nextAfter(consistencyTier)

    val consistencyProgress: Float
        get() = ConsistencyTier.progressTowardNext(focusIntegrityStreak, clarityXp)

    val consistencyScore: Int
        get() = ConsistencyTier.computeScore(focusIntegrityStreak, clarityXp)

    val weeklyShieldsRemaining: Int
        get() = (weeklyShieldsTotal - weeklyShieldsUsed).coerceAtLeast(0)

    val canRestoreShieldWithAd: Boolean
        get() = isProUnlocked || adRestoredShieldsThisWeek < FREE_AD_SHIELD_WEEKLY_CAP

    val impulseResistanceRatePercent: Int
        get() {
            val total = resistedImpulses + mindfulPassesCount
            if (total == 0) return 0
            return ((resistedImpulses.toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)
        }

    val estimatedTimeSavedMinutes: Int
        get() {
            val fromResisted = resistedImpulses * 6
            val fromFocus = recentSessions.sumOf { it.durationMinutes }
            return fromResisted + fromFocus
        }

    val activeRhythmCount: Int
        get() = rhythms.count { it.isEnabled }

    val rhythmIntegrityPercent: Int
        get() {
            val active = rhythms.filter { it.isEnabled }
            if (active.isEmpty()) return 0
            val completed = active.sumOf { it.completedThisWeek }
            val target = active.sumOf { it.targetThisWeek }.coerceAtLeast(1)
            return ((completed.toFloat() / target.toFloat()) * 100f).toInt().coerceIn(0, 100)
        }

    companion object {
        const val FREE_GATEWAY_LIMIT = 3
        const val FREE_ACTIVE_RHYTHM_LIMIT = 1
        const val FREE_AD_SHIELD_WEEKLY_CAP = 1

        fun currentWeekKey(nowMs: Long = System.currentTimeMillis()): String {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
            return "${cal.get(Calendar.YEAR)}-W${cal.get(Calendar.WEEK_OF_YEAR)}"
        }

        fun defaultTriggerCounts(): Map<String, Int> = linkedMapOf(
            "Boredom & Waiting" to 5,
            "Stress / Avoidance" to 3,
            "Habit Loop" to 3,
            "FOMO / Notifications" to 2,
        )

        fun defaultRhythms(): List<AttentionRhythmItem> = listOf(
            PsychologyBlueprint.catalog.first().toRhythmItem("rhythm_cortisol_default").copy(
                completedThisWeek = 6,
                targetThisWeek = 7,
            ),
        )

        fun defaultGateways(): List<ImpulseGatewayItem> = listOf(
            ImpulseGatewayItem(
                id = "gw_youtube",
                appName = "YouTube",
                opensUsed = 1,
                opensLimit = 4,
                category = "Video",
                resistedCount = 5,
                packageName = "com.google.android.youtube",
            ),
            ImpulseGatewayItem(
                id = "gw_instagram",
                appName = "Instagram",
                opensUsed = 0,
                opensLimit = 3,
                category = "Social",
                resistedCount = 4,
                packageName = "com.instagram.android",
            ),
            ImpulseGatewayItem(
                id = "gw_tiktok",
                appName = "TikTok",
                opensUsed = 2,
                opensLimit = 5,
                category = "Short Video",
                resistedCount = 6,
                packageName = "com.zhiliaoapp.musically",
            ),
        )

        fun defaultSessions(nowMs: Long = System.currentTimeMillis()): List<FocusSessionRecord> = listOf(
            FocusSessionRecord(
                id = "sess_1",
                title = "Deep Reading & Notes",
                durationMinutes = 45,
                isUlyssesPact = true,
                clarityXpAwarded = 25,
                completedAtMs = nowMs - 3 * 3_600_000L,
            ),
            FocusSessionRecord(
                id = "sess_2",
                title = "Morning Strategy Block",
                durationMinutes = 25,
                isUlyssesPact = false,
                clarityXpAwarded = 25,
                completedAtMs = nowMs - 22 * 3_600_000L,
            ),
            FocusSessionRecord(
                id = "sess_3",
                title = "Screen-Free Walk",
                durationMinutes = 30,
                isUlyssesPact = true,
                clarityXpAwarded = 25,
                completedAtMs = nowMs - 28 * 3_600_000L,
            ),
        )
    }
}

/**
 * Lightweight local SharedPreferences store for all interactive Anchor screen state.
 */
class AnchorPrefsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadFromPrefs())
    val state: StateFlow<AnchorInteractiveState> = _state.asStateFlow()

    private fun loadFromPrefs(): AnchorInteractiveState {
        val gatewaysJson = prefs.getString(KEY_GATEWAYS, null)
        val gateways = if (gatewaysJson != null) {
            parseGateways(gatewaysJson)
        } else {
            AnchorInteractiveState.defaultGateways()
        }

        val sessionsJson = prefs.getString(KEY_SESSIONS, null)
        val sessions = if (sessionsJson != null) {
            parseSessions(sessionsJson)
        } else {
            AnchorInteractiveState.defaultSessions()
        }

        val rhythmsJson = prefs.getString(KEY_RHYTHMS, null)
        val rhythms = if (rhythmsJson != null) {
            parseRhythms(rhythmsJson)
        } else {
            AnchorInteractiveState.defaultRhythms()
        }

        val triggerCountsJson = prefs.getString(KEY_TRIGGER_COUNTS, null)
        val triggerCounts = if (triggerCountsJson != null) {
            parseTriggerCounts(triggerCountsJson)
        } else {
            AnchorInteractiveState.defaultTriggerCounts()
        }

        var guestId = prefs.getString(KEY_GUEST_FOCUS_ID, null)
        if (guestId.isNullOrBlank()) {
            guestId = "ANC-${Random.nextInt(1000, 9999)}"
            prefs.edit().putString(KEY_GUEST_FOCUS_ID, guestId).apply()
        }

        val thisWeekKey = AnchorInteractiveState.currentWeekKey()
        val storedWeekKey = prefs.getString(KEY_AD_SHIELD_WEEK_KEY, thisWeekKey) ?: thisWeekKey
        val adRestoredCount = if (storedWeekKey == thisWeekKey) {
            prefs.getInt(KEY_AD_RESTORED_SHIELDS_WEEK, 0)
        } else {
            0
        }

        val legacyIronclad = prefs.getBoolean(KEY_IRONCLAD_MODE, false)
        val storedFrictionKey = prefs.getString(KEY_ULYSSES_FRICTION_LEVEL, null)
        val frictionLevel = if (storedFrictionKey != null) {
            UlyssesFrictionLevel.fromStorageKey(storedFrictionKey)
        } else if (legacyIronclad) {
            UlyssesFrictionLevel.IRONCLAD
        } else {
            UlyssesFrictionLevel.MINDFUL
        }

        return AnchorInteractiveState(
            focusIntegrityStreak = prefs.getInt(KEY_STREAK, 6),
            clarityXp = prefs.getInt(KEY_CLARITY_XP, 420),
            resistedImpulses = prefs.getInt(KEY_RESISTED_IMPULSES, 9),
            mindfulPassesCount = prefs.getInt(KEY_MINDFUL_PASSES, 4),
            weeklyShieldsUsed = prefs.getInt(KEY_SHIELDS_USED, 1),
            weeklyShieldsTotal = prefs.getInt(KEY_SHIELDS_TOTAL, 2),
            adRestoredShieldsThisWeek = adRestoredCount,
            adRestoredShieldsWeekKey = thisWeekKey,
            isStreakBroken = prefs.getBoolean(KEY_STREAK_BROKEN, false),
            isProUnlocked = prefs.getBoolean(KEY_PRO_UNLOCKED, false),
            ironcladModeEnabled = frictionLevel == UlyssesFrictionLevel.IRONCLAD,
            ulyssesFrictionLevel = frictionLevel,
            selectedPresetMinutes = prefs.getInt(KEY_PRESET_MINUTES, 25),
            customDurationMinutes = prefs.getInt(KEY_CUSTOM_MINUTES, 60),
            isCustomPresetSelected = prefs.getBoolean(KEY_IS_CUSTOM_PRESET, false),
            ulyssesPactEnabled = prefs.getBoolean(KEY_ULYSSES_PACT, false),
            budgetUsedMinutes = prefs.getInt(KEY_BUDGET_USED_MINUTES, 41),
            activeTriggerTag = prefs.getString(KEY_ACTIVE_TRIGGER, "") ?: "",
            triggerCounts = triggerCounts,
            gateways = gateways,
            recentSessions = sessions,
            rhythms = rhythms,
            guestFocusId = guestId,
            displayName = prefs.getString(KEY_DISPLAY_NAME, "Focused Mind") ?: "Focused Mind",
            isGoogleLinked = prefs.getBoolean(KEY_IS_GOOGLE_LINKED, false),
            linkedGoogleName = prefs.getString(KEY_LINKED_GOOGLE_NAME, "") ?: "",
            linkedGoogleEmail = prefs.getString(KEY_LINKED_GOOGLE_EMAIL, "") ?: "",
            partnerInviteCount = prefs.getInt(KEY_PARTNER_INVITE_COUNT, 0),
        )
    }

    private fun updateAndPersist(transform: (AnchorInteractiveState) -> AnchorInteractiveState) {
        val next = transform(_state.value)
        _state.value = next
        saveToPrefs(next)
    }

    private fun saveToPrefs(s: AnchorInteractiveState) {
        prefs.edit()
            .putInt(KEY_STREAK, s.focusIntegrityStreak)
            .putInt(KEY_CLARITY_XP, s.clarityXp)
            .putInt(KEY_RESISTED_IMPULSES, s.resistedImpulses)
            .putInt(KEY_MINDFUL_PASSES, s.mindfulPassesCount)
            .putInt(KEY_SHIELDS_USED, s.weeklyShieldsUsed)
            .putInt(KEY_SHIELDS_TOTAL, s.weeklyShieldsTotal)
            .putInt(KEY_AD_RESTORED_SHIELDS_WEEK, s.adRestoredShieldsThisWeek)
            .putString(KEY_AD_SHIELD_WEEK_KEY, s.adRestoredShieldsWeekKey)
            .putBoolean(KEY_STREAK_BROKEN, s.isStreakBroken)
            .putBoolean(KEY_PRO_UNLOCKED, s.isProUnlocked)
            .putBoolean(KEY_IRONCLAD_MODE, s.ulyssesFrictionLevel == UlyssesFrictionLevel.IRONCLAD)
            .putString(KEY_ULYSSES_FRICTION_LEVEL, s.ulyssesFrictionLevel.storageKey)
            .putInt(KEY_PRESET_MINUTES, s.selectedPresetMinutes)
            .putInt(KEY_CUSTOM_MINUTES, s.customDurationMinutes)
            .putBoolean(KEY_IS_CUSTOM_PRESET, s.isCustomPresetSelected)
            .putBoolean(KEY_ULYSSES_PACT, s.ulyssesPactEnabled)
            .putInt(KEY_BUDGET_USED_MINUTES, s.budgetUsedMinutes)
            .putString(KEY_ACTIVE_TRIGGER, s.activeTriggerTag)
            .putString(KEY_TRIGGER_COUNTS, serializeTriggerCounts(s.triggerCounts))
            .putString(KEY_GATEWAYS, serializeGateways(s.gateways))
            .putString(KEY_SESSIONS, serializeSessions(s.recentSessions))
            .putString(KEY_RHYTHMS, serializeRhythms(s.rhythms))
            .putString(KEY_GUEST_FOCUS_ID, s.guestFocusId)
            .putString(KEY_DISPLAY_NAME, s.displayName)
            .putBoolean(KEY_IS_GOOGLE_LINKED, s.isGoogleLinked)
            .putString(KEY_LINKED_GOOGLE_NAME, s.linkedGoogleName)
            .putString(KEY_LINKED_GOOGLE_EMAIL, s.linkedGoogleEmail)
            .putInt(KEY_PARTNER_INVITE_COUNT, s.partnerInviteCount)
            .apply()
    }

    fun updateDisplayName(newName: String) {
        val clean = newName.trim().take(36)
        if (clean.isEmpty()) return
        updateAndPersist { it.copy(displayName = clean) }
    }

    fun linkGoogleAccount(name: String, email: String) {
        // Upgrades Guest account in-place without resetting streaks, Clarity XP, gateways, or Pro status
        updateAndPersist { current ->
            current.copy(
                isGoogleLinked = true,
                linkedGoogleName = name.trim(),
                linkedGoogleEmail = email.trim(),
                displayName = current.displayName.ifBlank { name.trim() },
            )
        }
    }

    fun signOutGoogleAccount() {
        // Preserves local Guest progress (streaks, Clarity XP, gateways, rhythms, Pro status)
        updateAndPersist { current ->
            current.copy(
                isGoogleLinked = false,
                linkedGoogleName = "",
                linkedGoogleEmail = "",
            )
        }
    }

    fun recordPartnerInviteSent() {
        updateAndPersist { current ->
            current.copy(partnerInviteCount = current.partnerInviteCount + 1)
        }
    }

    fun reloadFromPrefs() {
        _state.value = loadFromPrefs()
    }

    fun setDarkThemeSnapshot(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_IS_DARK_THEME, isDark).apply()
    }

    fun isDarkThemeSnapshot(): Boolean = prefs.getBoolean(KEY_IS_DARK_THEME, false)

    fun recordAccessibilityDisclosureAccepted() {
        prefs.edit().putBoolean(KEY_ACCESSIBILITY_DISCLOSURE_ACCEPTED, true).commit()
    }

    fun isAccessibilityDisclosureAccepted(): Boolean =
        prefs.getBoolean(KEY_ACCESSIBILITY_DISCLOSURE_ACCEPTED, false)

    fun syncActiveTimer(
        isRunning: Boolean,
        isPaused: Boolean,
        totalSeconds: Int,
        remainingSeconds: Int,
    ) {
        val endEpochMs = if (isRunning) System.currentTimeMillis() + remainingSeconds * 1_000L else 0L
        prefs.edit()
            .putBoolean(KEY_TIMER_RUNNING, isRunning)
            .putBoolean(KEY_TIMER_PAUSED, isPaused)
            .putInt(KEY_TIMER_TOTAL_SEC, totalSeconds)
            .putInt(KEY_TIMER_PAUSED_REMAINING_SEC, remainingSeconds)
            .putLong(KEY_TIMER_END_EPOCH_MS, endEpochMs)
            .putBoolean(KEY_TIMER_BROKEN_BY_SERVICE, false)
            .apply()
    }

    fun clearActiveTimer() {
        prefs.edit()
            .putBoolean(KEY_TIMER_RUNNING, false)
            .putBoolean(KEY_TIMER_PAUSED, false)
            .putLong(KEY_TIMER_END_EPOCH_MS, 0L)
            .putInt(KEY_TIMER_PAUSED_REMAINING_SEC, 0)
            .putBoolean(KEY_TIMER_BROKEN_BY_SERVICE, false)
            .apply()
    }

    fun emergencyBreakFromService() {
        prefs.edit()
            .putBoolean(KEY_TIMER_RUNNING, false)
            .putBoolean(KEY_TIMER_PAUSED, false)
            .putLong(KEY_TIMER_END_EPOCH_MS, 0L)
            .putInt(KEY_TIMER_PAUSED_REMAINING_SEC, 0)
            .putBoolean(KEY_TIMER_BROKEN_BY_SERVICE, true)
            .apply()
    }

    fun consumeEmergencyBreakFromService(): Boolean {
        val broken = prefs.getBoolean(KEY_TIMER_BROKEN_BY_SERVICE, false)
        if (broken) {
            prefs.edit().putBoolean(KEY_TIMER_BROKEN_BY_SERVICE, false).apply()
        }
        return broken
    }

    fun remainingTimerSecondsNow(nowMs: Long = System.currentTimeMillis()): Int {
        val running = prefs.getBoolean(KEY_TIMER_RUNNING, false)
        return if (running) {
            val endEpochMs = prefs.getLong(KEY_TIMER_END_EPOCH_MS, 0L)
            ((endEpochMs - nowMs) / 1_000L).toInt().coerceAtLeast(0)
        } else {
            prefs.getInt(KEY_TIMER_PAUSED_REMAINING_SEC, 0).coerceAtLeast(0)
        }
    }

    fun isFocusTimerRunningNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        val running = prefs.getBoolean(KEY_TIMER_RUNNING, false)
        val isBreak = prefs.getBoolean(KEY_TIMER_IS_BREAK, false)
        return running && !isBreak && remainingTimerSecondsNow(nowMs) > 0
    }

    fun isUlyssesPactTimerActiveNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        val running = prefs.getBoolean(KEY_TIMER_RUNNING, false)
        val ulyssesEnabled = prefs.getBoolean(KEY_ULYSSES_PACT, false)
        val isBreak = prefs.getBoolean(KEY_TIMER_IS_BREAK, false)
        return running && !isBreak && ulyssesEnabled && remainingTimerSecondsNow(nowMs) > 0
    }

    fun startBreakTimer(durationMinutes: Int) {
        val safeMinutes = durationMinutes.coerceIn(1, 180)
        val endEpochMs = System.currentTimeMillis() + safeMinutes * 60_000L
        prefs.edit()
            .putLong(KEY_BREAK_END_EPOCH_MS, endEpochMs)
            .putBoolean(KEY_TIMER_IS_BREAK, true)
            .commit()
    }

    fun clearBreakTimer() {
        prefs.edit()
            .putLong(KEY_BREAK_END_EPOCH_MS, 0L)
            .putBoolean(KEY_TIMER_IS_BREAK, false)
            .commit()
    }

    fun isBreakTimerActiveNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        val breakEndMs = prefs.getLong(KEY_BREAK_END_EPOCH_MS, 0L)
        if (breakEndMs > nowMs) return true
        val running = prefs.getBoolean(KEY_TIMER_RUNNING, false)
        val isBreak = prefs.getBoolean(KEY_TIMER_IS_BREAK, false)
        return running && isBreak && remainingTimerSecondsNow(nowMs) > 0
    }

    fun hasActivePassForPackage(
        packageName: String,
        appLabel: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        return getPassExpiryTimestampForPackage(packageName, appLabel, nowMs) > nowMs
    }

    fun getPassExpiryTimestampForPackage(
        packageName: String,
        appLabel: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ): Long {
        val rawPasses = prefs.getString(KEY_PACKAGE_PASSES_JSON, null)
        if (!rawPasses.isNullOrBlank() && packageName.isNotBlank()) {
            val packageExpiry = runCatching {
                JSONObject(rawPasses).optLong(packageName, 0L)
            }.getOrDefault(0L)
            if (packageExpiry > nowMs) return packageExpiry
        }
        val matchedGateway = findGatewayForApp(packageName, appLabel)
        val gwExpiry = matchedGateway?.activePassUntilMs ?: 0L
        return if (gwExpiry > nowMs) gwExpiry else 0L
    }

    fun getPassIntentionForPackage(
        packageName: String,
        appLabel: String = "",
    ): String {
        val rawIntentions = prefs.getString(KEY_PASS_INTENTIONS_JSON, null)
        if (!rawIntentions.isNullOrBlank()) {
            val json = runCatching { JSONObject(rawIntentions) }.getOrNull()
            if (json != null) {
                if (packageName.isNotBlank()) {
                    val pkgIntention = json.optString(packageName, "").trim()
                    if (pkgIntention.isNotEmpty()) return pkgIntention
                }
                val matchedGateway = findGatewayForApp(packageName, appLabel)
                if (matchedGateway != null && matchedGateway.packageName.isNotBlank()) {
                    val gwIntention = json.optString(matchedGateway.packageName, "").trim()
                    if (gwIntention.isNotEmpty()) return gwIntention
                }
            }
        }
        return prefs.getString(KEY_LAST_MINDFUL_INTENTION, "")?.trim().orEmpty()
    }

    fun getCooldownEndTimestampForPackage(
        packageName: String,
        appLabel: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Long {
        val rawCooldowns = prefs.getString(KEY_PACKAGE_COOLDOWNS_JSON, null)
        if (!rawCooldowns.isNullOrBlank() && packageName.isNotBlank()) {
            val cooldownEnd = runCatching {
                JSONObject(rawCooldowns).optLong(packageName, 0L)
            }.getOrDefault(0L)
            if (cooldownEnd > nowMs) return cooldownEnd
        }
        val matchedGateway = findGatewayForApp(packageName, appLabel)
        val gwCooldown = matchedGateway?.cooldownUntilMs ?: 0L
        return if (gwCooldown > nowMs) gwCooldown else 0L
    }

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun getDailyInterceptCount(
        packageOrGatewayKey: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        val key = dailyOpensPrefKey(packageOrGatewayKey, nowMs)
        return prefs.getInt(key, 0).coerceAtLeast(0)
    }

    fun incrementDailyInterceptCount(
        packageOrGatewayKey: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        val key = dailyOpensPrefKey(packageOrGatewayKey, nowMs)
        val next = prefs.getInt(key, 0).coerceAtLeast(0) + 1
        prefs.edit().putInt(key, next).commit()
        return next
    }

    fun pauseSecondsForDailyCount(openNumber: Int): Int = when {
        openNumber <= 1 -> 6
        openNumber == 2 -> 12
        else -> 20
    }

    private fun dailyOpensPrefKey(packageOrGatewayKey: String, nowMs: Long): String {
        val cleanKey = packageOrGatewayKey.trim().ifBlank { "default" }
        return "${KEY_DAILY_OPENS_PREFIX}${cleanKey}_${todayDateKey(nowMs)}"
    }

    fun incrementHeldNotificationCount(packageName: String): Int {
        val cleanPkg = packageName.trim()
        if (cleanPkg.isEmpty()) return 0
        val key = "$KEY_HELD_NOTIF_PREFIX$cleanPkg"
        val next = prefs.getInt(key, 0).coerceAtLeast(0) + 1
        prefs.edit().putInt(key, next).apply()
        return next
    }

    fun consumeHeldNotificationDigest(): CalmDigestSummary? {
        val heldEntries = prefs.all.entries.mapNotNull { (key, value) ->
            if (!key.startsWith(KEY_HELD_NOTIF_PREFIX)) return@mapNotNull null
            val pkg = key.removePrefix(KEY_HELD_NOTIF_PREFIX)
            val count = (value as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            key to (pkg to count)
        }
        if (heldEntries.isEmpty()) return null

        val editor = prefs.edit()
        heldEntries.forEach { (key, _) ->
            editor.putInt(key, 0)
        }
        editor.apply()

        val nonZero = heldEntries.map { it.second }.filter { (_, count) -> count > 0 }
        if (nonZero.isEmpty()) return null

        val mergedByApp = linkedMapOf<String, Int>()
        nonZero.forEach { (pkg, count) ->
            val appName = resolveFriendlyAppName(pkg)
            mergedByApp[appName] = (mergedByApp[appName] ?: 0) + count
        }

        val sortedCounts = mergedByApp.entries
            .map { CalmDigestAppCount(appName = it.key, count = it.value) }
            .sortedByDescending { it.count }
        val totalCount = sortedCounts.sumOf { it.count }
        if (totalCount <= 0) return null

        val notifWord = if (totalCount == 1) "notification" else "notifications"
        val appsPhrase = formatAppListPhrase(sortedCounts.map { it.appName })
        val summaryText = "Calm Digest • Anchor held $totalCount $notifWord from $appsPhrase while you focused"

        return CalmDigestSummary(
            totalHeldCount = totalCount,
            appCounts = sortedCounts,
            summaryText = summaryText,
        )
    }

    private fun resolveFriendlyAppName(packageName: String): String {
        val matchedGateway = findGatewayForApp(packageName, "")
        if (matchedGateway != null && matchedGateway.appName.isNotBlank()) {
            return matchedGateway.appName
        }
        val pmLabel = runCatching {
            val info = appContext.packageManager.getApplicationInfo(packageName, 0)
            appContext.packageManager.getApplicationLabel(info).toString().trim()
        }.getOrNull()
        if (!pmLabel.isNullOrBlank()) return pmLabel

        val lower = packageName.lowercase()
        return when {
            lower.contains("instagram") -> "Instagram"
            lower.contains("youtube") -> "YouTube"
            lower.contains("musically") || lower.contains("tiktok") -> "TikTok"
            lower.contains("twitter") || lower == "com.twitter.android" -> "X / Twitter"
            lower.contains("reddit") -> "Reddit"
            else -> packageName.substringAfterLast('.')
                .replaceFirstChar { it.uppercase() }
                .ifBlank { packageName }
        }
    }

    private fun formatAppListPhrase(appNames: List<String>): String {
        return when (appNames.size) {
            0 -> "selected apps"
            1 -> appNames[0]
            2 -> "${appNames[0]} and ${appNames[1]}"
            3 -> "${appNames[0]}, ${appNames[1]}, and ${appNames[2]}"
            else -> "${appNames[0]}, ${appNames[1]}, and ${appNames.size - 2} more"
        }
    }

    fun findGatewayForApp(packageName: String, appLabel: String): ImpulseGatewayItem? {
        val lowerPkg = packageName.lowercase()
        val lowerLabel = appLabel.lowercase()
        return _state.value.gateways.firstOrNull { gw ->
            val pkgMatch = gw.packageName.isNotBlank() && gw.packageName.equals(packageName, ignoreCase = true)
            val labelMatch = gw.appName.equals(appLabel, ignoreCase = true) ||
                lowerLabel.contains(gw.appName.lowercase()) ||
                (gw.appName.equals("YouTube", ignoreCase = true) && lowerPkg.contains("youtube")) ||
                (gw.appName.equals("Instagram", ignoreCase = true) && lowerPkg.contains("instagram")) ||
                (gw.appName.equals("TikTok", ignoreCase = true) &&
                    (lowerPkg.contains("musically") || lowerPkg.contains("tiktok")))
            pkgMatch || labelMatch
        }
    }

    fun isRhythmWithinWindowNow(
        rhythm: AttentionRhythmItem,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        if (!rhythm.isEnabled) return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val dayIndex = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
        if (dayIndex !in rhythm.daysActive) return false
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val startMin = rhythm.startHour * 60 + rhythm.startMinute
        val endMin = rhythm.endHour * 60 + rhythm.endMinute
        return if (endMin >= startMin) {
            nowMinutes in startMin until endMin
        } else {
            // Overnight window (e.g., 10:00 PM - 7:00 AM)
            nowMinutes >= startMin || nowMinutes < endMin
        }
    }

    fun findAnyActiveRhythmNow(nowMs: Long = System.currentTimeMillis()): AttentionRhythmItem? {
        return _state.value.rhythms.firstOrNull { isRhythmWithinWindowNow(it, nowMs) }
    }

    fun findActiveRhythmForApp(appLabel: String, packageName: String, nowMs: Long = System.currentTimeMillis()): AttentionRhythmItem? {
        val lowerPkg = packageName.lowercase()
        val lowerLabel = appLabel.lowercase()

        return _state.value.rhythms.firstOrNull { rhythm ->
            if (!isRhythmWithinWindowNow(rhythm, nowMs)) return@firstOrNull false

            rhythm.blockedApps.any { blocked ->
                val b = blocked.lowercase()
                lowerLabel == b || lowerLabel.contains(b) || lowerPkg.contains(b.replace(" ", ""))
            }
        }
    }

    fun remainingRhythmSeconds(rhythm: AttentionRhythmItem, nowMs: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
        val endSec = rhythm.endHour * 3600 + rhythm.endMinute * 60
        return if (endSec >= nowSec) {
            endSec - nowSec
        } else {
            (24 * 3600 - nowSec) + endSec
        }.coerceAtLeast(0)
    }

    fun isTrackedSocialPackage(packageName: String, appLabel: String): Boolean {
        if (findGatewayForApp(packageName, appLabel) != null) return true
        val lowerPkg = packageName.lowercase()
        val lowerLabel = appLabel.lowercase()
        val knownTokens = listOf("youtube", "instagram", "musically", "tiktok", "twitter", "reddit", "facebook", "snapchat", "threads")
        return knownTokens.any { lowerPkg.contains(it) || lowerLabel.contains(it) }
    }

    fun selectPreset(minutes: Int, isCustom: Boolean = false) {
        updateAndPersist { current ->
            current.copy(
                selectedPresetMinutes = minutes.coerceIn(1, 180),
                customDurationMinutes = if (isCustom) minutes.coerceIn(1, 180) else current.customDurationMinutes,
                isCustomPresetSelected = isCustom,
            )
        }
    }

    fun setUlyssesPactEnabled(enabled: Boolean) {
        updateAndPersist { it.copy(ulyssesPactEnabled = enabled) }
    }

    fun setUlyssesFrictionLevel(level: UlyssesFrictionLevel) {
        updateAndPersist { current ->
            current.copy(
                ulyssesFrictionLevel = level,
                ironcladModeEnabled = level == UlyssesFrictionLevel.IRONCLAD,
            )
        }
    }

    fun setProUnlocked(unlocked: Boolean) {
        updateAndPersist { current ->
            current.copy(isProUnlocked = unlocked)
        }
    }

    fun completeFocusSession(durationMinutes: Int, wasUlyssesPact: Boolean, xpAwarded: Int = 25) {
        val now = System.currentTimeMillis()
        updateAndPersist { current ->
            val record = FocusSessionRecord(
                id = "sess_$now",
                title = if (wasUlyssesPact) "Ulysses Pact Session" else "Intentional Anchor",
                durationMinutes = durationMinutes,
                isUlyssesPact = wasUlyssesPact,
                clarityXpAwarded = xpAwarded,
                completedAtMs = now,
            )
            current.copy(
                clarityXp = current.clarityXp + xpAwarded,
                recentSessions = (listOf(record) + current.recentSessions).take(12),
            )
        }
    }

    fun recordResistedImpulse(triggerTag: String, gatewayId: String? = null, xpAwarded: Int = 15) {
        updateAndPersist { current ->
            val updatedTriggers = current.triggerCounts.toMutableMap().apply {
                put(triggerTag, (get(triggerTag) ?: 0) + 1)
            }
            val updatedGateways = if (gatewayId != null) {
                current.gateways.map { gw ->
                    if (gw.id == gatewayId) gw.copy(resistedCount = gw.resistedCount + 1) else gw
                }
            } else {
                current.gateways
            }
            current.copy(
                clarityXp = current.clarityXp + xpAwarded,
                resistedImpulses = current.resistedImpulses + 1,
                activeTriggerTag = triggerTag,
                triggerCounts = updatedTriggers,
                gateways = updatedGateways,
            )
        }
    }

    fun recordMindfulPass(
        triggerTag: String,
        gatewayId: String?,
        minutesDeducted: Int = 5,
        packageName: String = "",
        intention: String = "",
    ) {
        val now = System.currentTimeMillis()
        val passExpiryTimestamp = now + (minutesDeducted * 60 * 1000L)
        val cooldownEndTimestamp = now + ((minutesDeducted + MANDATORY_COOLDOWN_MINUTES) * 60 * 1000L)
        var resolvedPackageName = packageName.trim()
        val cleanIntention = intention.trim()

        updateAndPersist { current ->
            val updatedTriggers = current.triggerCounts.toMutableMap().apply {
                put(triggerTag, (get(triggerTag) ?: 0) + 1)
            }
            val updatedGateways = if (gatewayId != null) {
                current.gateways.map { gw ->
                    if (gw.id == gatewayId) {
                        if (resolvedPackageName.isBlank() && gw.packageName.isNotBlank()) {
                            resolvedPackageName = gw.packageName
                        }
                        gw.copy(
                            opensUsed = gw.opensUsed + 1,
                            activePassUntilMs = passExpiryTimestamp,
                            cooldownUntilMs = cooldownEndTimestamp,
                        )
                    } else {
                        gw
                    }
                }
            } else {
                current.gateways
            }
            current.copy(
                mindfulPassesCount = current.mindfulPassesCount + 1,
                budgetUsedMinutes = current.budgetUsedMinutes + minutesDeducted,
                activeTriggerTag = triggerTag,
                triggerCounts = updatedTriggers,
                gateways = updatedGateways,
            )
        }

        val editor = prefs.edit()
            .putString(KEY_GATEWAYS, serializeGateways(_state.value.gateways))
            .putString(KEY_LAST_MINDFUL_INTENTION, cleanIntention)

        if (resolvedPackageName.isNotBlank()) {
            val existingPassesRaw = prefs.getString(KEY_PACKAGE_PASSES_JSON, null)
            val passesObj = runCatching {
                if (existingPassesRaw.isNullOrBlank()) JSONObject() else JSONObject(existingPassesRaw)
            }.getOrElse { JSONObject() }
            passesObj.put(resolvedPackageName, passExpiryTimestamp)
            editor.putString(KEY_PACKAGE_PASSES_JSON, passesObj.toString())

            val existingCooldownsRaw = prefs.getString(KEY_PACKAGE_COOLDOWNS_JSON, null)
            val cooldownsObj = runCatching {
                if (existingCooldownsRaw.isNullOrBlank()) JSONObject() else JSONObject(existingCooldownsRaw)
            }.getOrElse { JSONObject() }
            cooldownsObj.put(resolvedPackageName, cooldownEndTimestamp)
            editor.putString(KEY_PACKAGE_COOLDOWNS_JSON, cooldownsObj.toString())

            val existingIntentionsRaw = prefs.getString(KEY_PASS_INTENTIONS_JSON, null)
            val intentionsObj = runCatching {
                if (existingIntentionsRaw.isNullOrBlank()) JSONObject() else JSONObject(existingIntentionsRaw)
            }.getOrElse { JSONObject() }
            intentionsObj.put(resolvedPackageName, cleanIntention)
            editor.putString(KEY_PASS_INTENTIONS_JSON, intentionsObj.toString())
        }
        editor.commit()
    }

    fun addGateway(
        appName: String,
        opensLimit: Int,
        category: String = "App",
        packageName: String = "",
    ): Boolean {
        val current = _state.value
        if (!current.isProUnlocked && current.gateways.size >= AnchorInteractiveState.FREE_GATEWAY_LIMIT) {
            return false
        }
        val cleanName = appName.trim()
        if (cleanName.isEmpty()) return false
        updateAndPersist { state ->
            val newItem = ImpulseGatewayItem(
                id = "gw_${System.currentTimeMillis()}",
                appName = cleanName,
                opensUsed = 0,
                opensLimit = opensLimit.coerceIn(1, 12),
                category = category,
                packageName = packageName,
            )
            state.copy(gateways = state.gateways + newItem)
        }
        return true
    }

    fun removeGateway(gatewayId: String) {
        updateAndPersist { current ->
            current.copy(gateways = current.gateways.filterNot { it.id == gatewayId })
        }
    }

    fun restoreStreakWithShield(viaAd: Boolean = false): Boolean {
        val current = _state.value
        val thisWeekKey = AnchorInteractiveState.currentWeekKey()
        val usedThisWeek = if (current.adRestoredShieldsWeekKey == thisWeekKey) {
            current.adRestoredShieldsThisWeek
        } else {
            0
        }
        if (viaAd && !current.isProUnlocked && usedThisWeek >= AnchorInteractiveState.FREE_AD_SHIELD_WEEKLY_CAP) {
            return false
        }
        updateAndPersist { state ->
            val restoredShieldsUsed = (state.weeklyShieldsUsed - 1).coerceAtLeast(0)
            val nextAdCount = if (viaAd && !state.isProUnlocked) usedThisWeek + 1 else usedThisWeek
            state.copy(
                weeklyShieldsUsed = restoredShieldsUsed,
                adRestoredShieldsThisWeek = nextAdCount,
                adRestoredShieldsWeekKey = thisWeekKey,
                isStreakBroken = false,
                focusIntegrityStreak = if (state.isStreakBroken) state.focusIntegrityStreak + 1 else state.focusIntegrityStreak,
            )
        }
        return true
    }

    /** Returns false when blocked by the Free 1-active-schedule limit. */
    fun addOrUpdateRhythm(item: AttentionRhythmItem): Boolean {
        val current = _state.value
        val existing = current.rhythms.find { it.id == item.id }
        val activeOthers = current.rhythms.count { it.isEnabled && it.id != item.id }
        if (item.isEnabled && !current.isProUnlocked && activeOthers >= AnchorInteractiveState.FREE_ACTIVE_RHYTHM_LIMIT) {
            return false
        }
        updateAndPersist { state ->
            val updatedList = if (existing != null) {
                state.rhythms.map { if (it.id == item.id) item else it }
            } else {
                state.rhythms + item
            }
            state.copy(rhythms = updatedList)
        }
        return true
    }

    /** Returns false when enabling a 2nd schedule on the Free tier. */
    fun toggleRhythmEnabled(rhythmId: String, enabled: Boolean): Boolean {
        val current = _state.value
        if (enabled && !current.isProUnlocked) {
            val activeOthers = current.rhythms.count { it.isEnabled && it.id != rhythmId }
            if (activeOthers >= AnchorInteractiveState.FREE_ACTIVE_RHYTHM_LIMIT) {
                return false
            }
        }
        updateAndPersist { state ->
            state.copy(
                rhythms = state.rhythms.map {
                    if (it.id == rhythmId) it.copy(isEnabled = enabled) else it
                },
            )
        }
        return true
    }

    fun deleteRhythm(rhythmId: String) {
        updateAndPersist { current ->
            current.copy(rhythms = current.rhythms.filterNot { it.id == rhythmId })
        }
    }

    fun serializeGateways(list: List<ImpulseGatewayItem>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("appName", item.appName)
                    .put("opensUsed", item.opensUsed)
                    .put("opensLimit", item.opensLimit)
                    .put("category", item.category)
                    .put("resistedCount", item.resistedCount)
                    .put("packageName", item.packageName)
                    .put("activePassUntilMs", item.activePassUntilMs)
                    .put("cooldownUntilMs", item.cooldownUntilMs),
            )
        }
        return array.toString()
    }

    private fun parseGateways(raw: String): List<ImpulseGatewayItem> = runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    ImpulseGatewayItem(
                        id = obj.optString("id", "gw_$i"),
                        appName = obj.optString("appName", "App"),
                        opensUsed = obj.optInt("opensUsed", 0),
                        opensLimit = obj.optInt("opensLimit", 4),
                        category = obj.optString("category", "App"),
                        resistedCount = obj.optInt("resistedCount", 0),
                        packageName = obj.optString("packageName", ""),
                        activePassUntilMs = obj.optLong("activePassUntilMs", 0L),
                        cooldownUntilMs = obj.optLong("cooldownUntilMs", 0L),
                    ),
                )
            }
        }
    }.getOrElse { AnchorInteractiveState.defaultGateways() }

    private fun serializeSessions(list: List<FocusSessionRecord>): String {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("durationMinutes", item.durationMinutes)
                    .put("isUlyssesPact", item.isUlyssesPact)
                    .put("clarityXpAwarded", item.clarityXpAwarded)
                    .put("completedAtMs", item.completedAtMs),
            )
        }
        return array.toString()
    }

    private fun parseSessions(raw: String): List<FocusSessionRecord> = runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    FocusSessionRecord(
                        id = obj.optString("id", "sess_$i"),
                        title = obj.optString("title", "Focus Session"),
                        durationMinutes = obj.optInt("durationMinutes", 25),
                        isUlyssesPact = obj.optBoolean("isUlyssesPact", false),
                        clarityXpAwarded = obj.optInt("clarityXpAwarded", 25),
                        completedAtMs = obj.optLong("completedAtMs", System.currentTimeMillis()),
                    ),
                )
            }
        }
    }.getOrElse { AnchorInteractiveState.defaultSessions() }

    private fun serializeRhythms(list: List<AttentionRhythmItem>): String {
        val array = JSONArray()
        list.forEach { item ->
            val daysJson = JSONArray().apply { item.daysActive.sorted().forEach { put(it) } }
            val appsJson = JSONArray().apply { item.blockedApps.forEach { put(it) } }
            val tagsJson = JSONArray().apply { item.neuroscienceTags.forEach { put(it) } }
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("startHour", item.startHour)
                    .put("startMinute", item.startMinute)
                    .put("endHour", item.endHour)
                    .put("endMinute", item.endMinute)
                    .put("daysActive", daysJson)
                    .put("blockedApps", appsJson)
                    .put("frictionLevel", item.frictionLevel)
                    .put("neuroscienceTags", tagsJson)
                    .put("iconKey", item.iconKey)
                    .put("isEnabled", item.isEnabled)
                    .put("completedThisWeek", item.completedThisWeek)
                    .put("targetThisWeek", item.targetThisWeek),
            )
        }
        return array.toString()
    }

    private fun parseRhythms(raw: String): List<AttentionRhythmItem> = runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val days = buildSet {
                    val arr = obj.optJSONArray("daysActive")
                    if (arr != null) for (d in 0 until arr.length()) add(arr.getInt(d))
                }.ifEmpty { setOf(0, 1, 2, 3, 4, 5, 6) }
                val apps = buildList {
                    val arr = obj.optJSONArray("blockedApps")
                    if (arr != null) for (a in 0 until arr.length()) add(arr.getString(a))
                }
                val tags = buildList {
                    val arr = obj.optJSONArray("neuroscienceTags")
                    if (arr != null) for (t in 0 until arr.length()) add(arr.getString(t))
                }
                add(
                    AttentionRhythmItem(
                        id = obj.optString("id", "rhythm_$i"),
                        title = obj.optString("title", "Attention Rhythm"),
                        startHour = obj.optInt("startHour", 7),
                        startMinute = obj.optInt("startMinute", 0),
                        endHour = obj.optInt("endHour", 8),
                        endMinute = obj.optInt("endMinute", 30),
                        daysActive = days,
                        blockedApps = apps,
                        frictionLevel = obj.optString("frictionLevel", AttentionRhythmItem.FRICTION_BREATH),
                        neuroscienceTags = tags,
                        iconKey = obj.optString("iconKey", "clock"),
                        isEnabled = obj.optBoolean("isEnabled", true),
                        completedThisWeek = obj.optInt("completedThisWeek", 5),
                        targetThisWeek = obj.optInt("targetThisWeek", 6),
                    ),
                )
            }
        }
    }.getOrElse { AnchorInteractiveState.defaultRhythms() }

    private fun serializeTriggerCounts(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun parseTriggerCounts(raw: String): Map<String, Int> = runCatching {
        val obj = JSONObject(raw)
        val result = AnchorInteractiveState.defaultTriggerCounts().toMutableMap()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            result[k] = obj.optInt(k, result[k] ?: 0)
        }
        result
    }.getOrElse { AnchorInteractiveState.defaultTriggerCounts() }

    companion object {
        private const val PREFS_NAME = "anchor_interactive_prefs"
        private const val KEY_STREAK = "focus_integrity_streak"
        private const val KEY_CLARITY_XP = "clarity_xp"
        private const val KEY_RESISTED_IMPULSES = "resisted_impulses"
        private const val KEY_MINDFUL_PASSES = "mindful_passes_count"
        private const val KEY_SHIELDS_USED = "weekly_shields_used"
        private const val KEY_SHIELDS_TOTAL = "weekly_shields_total"
        private const val KEY_AD_RESTORED_SHIELDS_WEEK = "ad_restored_shields_this_week"
        private const val KEY_AD_SHIELD_WEEK_KEY = "ad_restored_shields_week_key"
        private const val KEY_STREAK_BROKEN = "is_streak_broken"
        private const val KEY_PRO_UNLOCKED = "is_pro_unlocked"
        private const val KEY_IRONCLAD_MODE = "ironclad_mode_enabled"
        private const val KEY_ULYSSES_FRICTION_LEVEL = "ulysses_friction_level"
        private const val KEY_PRESET_MINUTES = "selected_preset_minutes"
        private const val KEY_CUSTOM_MINUTES = "custom_duration_minutes"
        private const val KEY_IS_CUSTOM_PRESET = "is_custom_preset_selected"
        private const val KEY_ULYSSES_PACT = "ulysses_pact_enabled"
        private const val KEY_BUDGET_USED_MINUTES = "budget_used_minutes"
        private const val KEY_ACTIVE_TRIGGER = "active_trigger_tag"
        private const val KEY_TRIGGER_COUNTS = "trigger_counts_json"
        private const val KEY_GATEWAYS = "impulse_gateways_json"
        private const val KEY_SESSIONS = "recent_sessions_json"
        private const val KEY_RHYTHMS = "rhythm_schedules_json"
        private const val KEY_IS_DARK_THEME = "is_dark_theme_snapshot"
        private const val KEY_TIMER_RUNNING = "timer_is_running"
        private const val KEY_TIMER_PAUSED = "timer_is_paused"
        private const val KEY_TIMER_TOTAL_SEC = "timer_total_seconds"
        private const val KEY_TIMER_PAUSED_REMAINING_SEC = "timer_paused_remaining_seconds"
        private const val KEY_TIMER_END_EPOCH_MS = "timer_end_epoch_ms"
        private const val KEY_TIMER_BROKEN_BY_SERVICE = "timer_broken_by_service"
        private const val KEY_TIMER_IS_BREAK = "timer_is_break"
        private const val KEY_BREAK_END_EPOCH_MS = "break_timer_end_epoch_ms"
        private const val KEY_PACKAGE_PASSES_JSON = "package_active_passes_json"
        private const val KEY_PACKAGE_COOLDOWNS_JSON = "package_cooldowns_json"
        private const val KEY_PASS_INTENTIONS_JSON = "package_pass_intentions_json"
        private const val KEY_LAST_MINDFUL_INTENTION = "last_mindful_pass_intention"
        private const val KEY_DAILY_OPENS_PREFIX = "daily_opens_"
        private const val KEY_HELD_NOTIF_PREFIX = "held_notif_count_"
        private const val MANDATORY_COOLDOWN_MINUTES = 15
        private const val KEY_GUEST_FOCUS_ID = "guest_focus_id"
        private const val KEY_DISPLAY_NAME = "profile_display_name"
        private const val KEY_IS_GOOGLE_LINKED = "is_google_account_linked"
        private const val KEY_LINKED_GOOGLE_NAME = "linked_google_name"
        private const val KEY_LINKED_GOOGLE_EMAIL = "linked_google_email"
        private const val KEY_PARTNER_INVITE_COUNT = "partner_invite_count"
        private const val KEY_ACCESSIBILITY_DISCLOSURE_ACCEPTED = "accessibility_disclosure_accepted"
    }
}

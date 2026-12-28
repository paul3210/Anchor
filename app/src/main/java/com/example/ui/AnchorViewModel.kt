package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.FocusSoundscapeEngine
import com.example.data.auth.AuthRepository
import com.example.data.auth.SimulatedGoogleAuthRepository
import com.example.data.local.AnchorInteractiveState
import com.example.data.local.AnchorPrefsRepository
import com.example.data.local.AnchorUserPreferences
import com.example.data.local.AttentionRhythmItem
import com.example.data.local.CalmDigestSummary
import com.example.data.local.GatewayScheduleScope
import com.example.data.local.PsychologyBlueprint
import com.example.data.local.ThemeMode
import com.example.data.local.UlyssesFrictionLevel
import com.example.data.local.entity.AttentionRhythmEntity
import com.example.data.local.entity.TriggerLogEntity
import com.example.data.repository.AnchorRepository
import com.example.monetization.MonetizationLocator
import com.example.ui.overlays.ActiveInterceptionOverlay
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class AnchorTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRestMode: Boolean = false,
) {
    val isActive: Boolean
        get() = isRunning || isPaused
}

data class AnchorUiState(
    val isInitialized: Boolean = false,
    val preferences: AnchorUserPreferences = AnchorUserPreferences(),
    val interactive: AnchorInteractiveState = AnchorInteractiveState(),
    val attentionRhythms: List<AttentionRhythmEntity> = emptyList(),
    val triggerLogs: List<TriggerLogEntity> = emptyList(),
    val timerState: AnchorTimerState = AnchorTimerState(),
    val sessionCompletedDurationMinutes: Int? = null,
    val sessionCompletedXpAwarded: Int = 25,
    val sessionCompletedCalmDigest: CalmDigestSummary? = null,
    val bannerMessage: String? = null,
) {
    val remainingBudgetMinutes: Int
        get() = (preferences.dailyAttentionBudgetMinutes - interactive.budgetUsedMinutes).coerceAtLeast(0)

    val budgetProgress: Float
        get() {
            val budget = preferences.dailyAttentionBudgetMinutes.coerceAtLeast(1)
            return (interactive.budgetUsedMinutes.toFloat() / budget.toFloat()).coerceIn(0f, 1f)
        }

    val effectiveTriggerTag: String
        get() = interactive.activeTriggerTag.ifBlank { preferences.primaryTrigger }
}

class AnchorViewModel(
    private val repository: AnchorRepository,
    private val prefsRepository: AnchorPrefsRepository,
    private val authRepository: AuthRepository = SimulatedGoogleAuthRepository(),
    private val onStartUlyssesService: () -> Unit = {},
    private val onStartRhythmService: (String) -> Unit = {},
    private val onStopFocusService: () -> Unit = {},
    private val onSessionCompletedNotification: (durationMinutes: Int, wasUlyssesPact: Boolean, xpAwarded: Int) -> Unit = { _, _, _ -> },
    private val onSystemSurfacesSync: () -> Unit = {},
    private val onAutomationSchedulesChanged: () -> Unit = {},
) : ViewModel() {

    private val initialPreset = prefsRepository.state.value.selectedPresetMinutes
    private val timerState = MutableStateFlow(
        AnchorTimerState(
            totalSeconds = initialPreset * 60,
            remainingSeconds = initialPreset * 60,
        ),
    )
    private val _remainingSeconds = MutableStateFlow(initialPreset * 60)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private fun setTimerState(next: AnchorTimerState) {
        timerState.value = next
        _remainingSeconds.value = next.remainingSeconds
    }
    private val bannerMessage = MutableStateFlow<String?>(null)
    private val sessionCompletedMinutes = MutableStateFlow<Int?>(null)
    private val sessionCompletedXp = MutableStateFlow(25)
    private val sessionCompletedCalmDigest = MutableStateFlow<CalmDigestSummary?>(null)
    private val _activeOverlay = MutableStateFlow<ActiveInterceptionOverlay?>(null)
    val activeOverlay: StateFlow<ActiveInterceptionOverlay?> = _activeOverlay
    private val _isAuthBusy = MutableStateFlow(false)
    val isAuthBusy: StateFlow<Boolean> = _isAuthBusy
    private val isSeeded = MutableStateFlow(false)
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            isSeeded.value = true
        }
        viewModelScope.launch {
            repository.userPreferences.collect { prefs ->
                prefsRepository.syncDailyBudgetSnapshot(prefs.dailyAttentionBudgetMinutes)
                prefsRepository.setOnboardingCompletedSnapshot(prefs.onboardingCompleted)
            }
        }
        restoreActiveTimerIfNeeded()
    }

    val uiState: StateFlow<AnchorUiState> = combine(
        repository.userPreferences,
        prefsRepository.state,
        repository.attentionRhythms,
        combine(
            sessionCompletedMinutes,
            sessionCompletedXp,
            sessionCompletedCalmDigest,
            timerState,
            bannerMessage,
            isSeeded,
        ) { arr ->
            MetaUiState(
                completedMinutes = arr[0] as Int?,
                completedXp = arr[1] as Int,
                calmDigest = arr[2] as CalmDigestSummary?,
                timer = arr[3] as AnchorTimerState,
                banner = arr[4] as String?,
                seeded = arr[5] as Boolean,
            )
        },
    ) { prefs, interactive, rhythms, meta ->
        AnchorUiState(
            isInitialized = meta.seeded,
            preferences = prefs,
            interactive = interactive,
            attentionRhythms = rhythms,
            timerState = meta.timer,
            sessionCompletedDurationMinutes = meta.completedMinutes,
            sessionCompletedXpAwarded = meta.completedXp,
            sessionCompletedCalmDigest = meta.calmDigest,
            bannerMessage = meta.banner,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnchorUiState(),
    )

    private data class MetaUiState(
        val completedMinutes: Int?,
        val completedXp: Int,
        val calmDigest: CalmDigestSummary?,
        val timer: AnchorTimerState,
        val banner: String?,
        val seeded: Boolean,
    )

    fun completeOnboarding(
        budgetMinutes: Int,
        primaryTrigger: String,
        selectedApps: List<Pair<String, String>> = emptyList(),
    ) {
        viewModelScope.launch {
            if (selectedApps.isNotEmpty()) {
                prefsRepository.applyOnboardingGateways(selectedApps)
            }
            prefsRepository.syncDailyBudgetSnapshot(budgetMinutes)
            prefsRepository.setOnboardingCompletedSnapshot(true)
            repository.completeOnboarding(budgetMinutes, primaryTrigger)
            onSystemSurfacesSync()
        }
    }

    fun toggleThemeMode(currentIsDark: Boolean) {
        viewModelScope.launch {
            val next = if (currentIsDark) ThemeMode.LIGHT else ThemeMode.DARK
            repository.setThemeMode(next)
        }
    }

    fun selectTimerPreset(minutes: Int, isCustom: Boolean = false) {
        if (timerState.value.isActive) return
        prefsRepository.selectPreset(minutes, isCustom)
        val seconds = minutes.coerceIn(1, 180) * 60
        setTimerState(
            AnchorTimerState(
                isRunning = false,
                isPaused = false,
                totalSeconds = seconds,
                remainingSeconds = seconds,
            ),
        )
    }

    fun setSessionIntention(intention: String) {
        prefsRepository.setSessionIntention(intention)
    }

    fun setUlyssesPactEnabled(enabled: Boolean) {
        if (timerState.value.isActive) return
        prefsRepository.setUlyssesPactEnabled(enabled)
    }

    fun setUlyssesFrictionLevel(level: UlyssesFrictionLevel) {
        if (timerState.value.isActive) return
        prefsRepository.setUlyssesFrictionLevel(level)
    }

    private fun restoreActiveTimerIfNeeded() {
        when {
            prefsRepository.isFocusTimerRunningNow() -> {
                val remaining = prefsRepository.remainingTimerSecondsNow()
                val total = prefsRepository.getTimerTotalSeconds().coerceAtLeast(remaining)
                setTimerState(
                    AnchorTimerState(
                        isRunning = true,
                        isPaused = false,
                        totalSeconds = total,
                        remainingSeconds = remaining,
                        isRestMode = false,
                    ),
                )
                onStartUlyssesService()
                launchCountdownLoop()
            }
            prefsRepository.hasExpiredRunningFocusTimer() -> {
                completeSessionAndAwardXp()
            }
            prefsRepository.isRestTimerRunningNow() -> {
                val remaining = prefsRepository.remainingTimerSecondsNow()
                val total = prefsRepository.getTimerTotalSeconds().coerceAtLeast(remaining)
                setTimerState(
                    AnchorTimerState(
                        isRunning = true,
                        isPaused = false,
                        totalSeconds = total,
                        remainingSeconds = remaining,
                        isRestMode = true,
                    ),
                )
                launchCountdownLoop()
            }
            prefsRepository.hasExpiredRunningRestTimer() -> {
                completeRestCountdown()
            }
            prefsRepository.isTimerPausedNow() -> {
                val remaining = prefsRepository.remainingTimerSecondsNow()
                val total = prefsRepository.getTimerTotalSeconds().coerceAtLeast(remaining)
                setTimerState(
                    AnchorTimerState(
                        isRunning = false,
                        isPaused = true,
                        totalSeconds = total,
                        remainingSeconds = remaining,
                        isRestMode = false,
                    ),
                )
            }
        }
    }

    private fun launchCountdownLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (timerState.value.isRunning) {
                val persistedRemaining = prefsRepository.remainingTimerSecondsNow()
                if (persistedRemaining <= 0) {
                    _remainingSeconds.value = 0
                    if (timerState.value.isRestMode) {
                        completeRestCountdown()
                    } else {
                        completeSessionAndAwardXp()
                    }
                    break
                }
                // Only update leaf remainingSeconds flow so AnchorUiState does not re-emit every second
                _remainingSeconds.value = persistedRemaining
                delay(1_000L)
            }
        }
    }

    fun startOrResumeTimer() {
        val current = timerState.value
        if (current.isRunning) return
        val currentSeconds = _remainingSeconds.value
        val startingSeconds = if (currentSeconds <= 0) {
            prefsRepository.state.value.selectedPresetMinutes * 60
        } else {
            currentSeconds
        }
        val total = if (currentSeconds <= 0 || current.isRestMode) startingSeconds else current.totalSeconds
        val actualStartSeconds = if (current.isRestMode) {
            prefsRepository.state.value.selectedPresetMinutes * 60
        } else {
            startingSeconds
        }
        val actualTotal = if (current.isRestMode) actualStartSeconds else total
        setTimerState(
            AnchorTimerState(
                isRunning = true,
                isPaused = false,
                totalSeconds = actualTotal,
                remainingSeconds = actualStartSeconds,
                isRestMode = false,
            ),
        )
        prefsRepository.clearBreakTimer()
        prefsRepository.syncActiveTimer(
            isRunning = true,
            isPaused = false,
            totalSeconds = actualTotal,
            remainingSeconds = actualStartSeconds,
        )
        onStartUlyssesService()
        onSystemSurfacesSync()
        launchCountdownLoop()
    }

    fun startFocusSessionForDuration(minutes: Int) {
        val coerced = minutes.coerceIn(1, 180)
        val isCustom = coerced !in setOf(25, 45, 90)
        prefsRepository.selectPreset(coerced, isCustom = isCustom)
        val total = coerced * 60
        setTimerState(
            AnchorTimerState(
                isRunning = true,
                isPaused = false,
                totalSeconds = total,
                remainingSeconds = total,
                isRestMode = false,
            ),
        )
        prefsRepository.clearBreakTimer()
        prefsRepository.syncActiveTimer(
            isRunning = true,
            isPaused = false,
            totalSeconds = total,
            remainingSeconds = total,
        )
        onStartUlyssesService()
        onSystemSurfacesSync()
        launchCountdownLoop()
    }

    fun pauseTimer() {
        if (timerState.value.isRestMode) return
        if (prefsRepository.state.value.ulyssesPactEnabled) return
        timerJob?.cancel()
        FocusSoundscapeEngine.stop()
        val current = timerState.value
        val remaining = prefsRepository.remainingTimerSecondsNow().takeIf { it > 0 } ?: _remainingSeconds.value
        setTimerState(current.copy(isRunning = false, isPaused = true, remainingSeconds = remaining))
        prefsRepository.syncActiveTimer(
            isRunning = false,
            isPaused = true,
            totalSeconds = current.totalSeconds,
            remainingSeconds = remaining,
        )
        syncRhythmOrStopService()
        onSystemSurfacesSync()
    }

    fun skipRestTimer() {
        if (!timerState.value.isRestMode) return
        timerJob?.cancel()
        prefsRepository.clearBreakTimer()
        prefsRepository.clearActiveTimer()
        val resetSeconds = prefsRepository.state.value.selectedPresetMinutes * 60
        setTimerState(
            AnchorTimerState(
                isRunning = false,
                isPaused = false,
                totalSeconds = resetSeconds,
                remainingSeconds = resetSeconds,
                isRestMode = false,
            ),
        )
        syncRhythmOrStopService()
        onSystemSurfacesSync()
    }

    fun emergencyBreakTimer() {
        timerJob?.cancel()
        FocusSoundscapeEngine.stop()
        val resetSeconds = prefsRepository.state.value.selectedPresetMinutes * 60
        setTimerState(
            AnchorTimerState(
                isRunning = false,
                isPaused = false,
                totalSeconds = resetSeconds,
                remainingSeconds = resetSeconds,
                isRestMode = false,
            ),
        )
        val calmDigest = prefsRepository.consumeHeldNotificationDigest()
        prefsRepository.clearBreakTimer()
        prefsRepository.clearActiveTimer()
        syncRhythmOrStopService()
        onSystemSurfacesSync()
        bannerMessage.value = if (calmDigest != null) {
            "Session unlocked early · ${calmDigest.summaryText}"
        } else {
            "Session unlocked early. Be kind and reset when ready."
        }
    }

    private fun computeDynamicClarityXp(
        durationMinutes: Int,
        ulyssesEnabled: Boolean,
        frictionLevel: UlyssesFrictionLevel,
    ): Int {
        val multiplier = if (!ulyssesEnabled) {
            1.0f
        } else {
            when (frictionLevel) {
                UlyssesFrictionLevel.MINDFUL -> 1.0f
                UlyssesFrictionLevel.STRICT -> 1.25f
                UlyssesFrictionLevel.IRONCLAD -> 1.5f
            }
        }
        return (durationMinutes * multiplier).roundToInt().coerceAtLeast(5)
    }

    private fun completeSessionAndAwardXp() {
        timerJob?.cancel()
        FocusSoundscapeEngine.stop()
        val interactive = prefsRepository.state.value
        val duration = interactive.selectedPresetMinutes
        val xpAwarded = computeDynamicClarityXp(
            durationMinutes = duration,
            ulyssesEnabled = interactive.ulyssesPactEnabled,
            frictionLevel = interactive.ulyssesFrictionLevel,
        )
        prefsRepository.completeFocusSession(
            durationMinutes = duration,
            wasUlyssesPact = interactive.ulyssesPactEnabled,
            xpAwarded = xpAwarded,
            sessionTitle = interactive.sessionIntention,
        )
        val calmDigest = prefsRepository.consumeHeldNotificationDigest()
        val autoRest = interactive.autoStartScreenFreeRest && (duration == 25 || duration == 45)
        if (autoRest) {
            val restSeconds = 5 * 60
            prefsRepository.startBreakTimer(5)
            prefsRepository.syncActiveTimer(
                isRunning = true,
                isPaused = false,
                totalSeconds = restSeconds,
                remainingSeconds = restSeconds,
            )
            setTimerState(
                AnchorTimerState(
                    isRunning = true,
                    isPaused = false,
                    totalSeconds = restSeconds,
                    remainingSeconds = restSeconds,
                    isRestMode = true,
                ),
            )
            syncRhythmOrStopService()
            onSessionCompletedNotification(duration, interactive.ulyssesPactEnabled, xpAwarded)
            onSystemSurfacesSync()
            sessionCompletedCalmDigest.value = calmDigest
            sessionCompletedXp.value = xpAwarded
            sessionCompletedMinutes.value = duration
            bannerMessage.value = "Anchor complete (+$xpAwarded XP) · 5m screen-free rest started"
            launchCountdownLoop()
        } else {
            val resetSeconds = duration * 60
            setTimerState(
                AnchorTimerState(
                    isRunning = false,
                    isPaused = false,
                    totalSeconds = resetSeconds,
                    remainingSeconds = resetSeconds,
                    isRestMode = false,
                ),
            )
            prefsRepository.clearBreakTimer()
            prefsRepository.clearActiveTimer()
            syncRhythmOrStopService()
            onSessionCompletedNotification(duration, interactive.ulyssesPactEnabled, xpAwarded)
            onSystemSurfacesSync()
            sessionCompletedCalmDigest.value = calmDigest
            sessionCompletedXp.value = xpAwarded
            sessionCompletedMinutes.value = duration
            bannerMessage.value = "Anchor complete · +$xpAwarded Clarity XP awarded"
        }
    }

    private fun completeRestCountdown() {
        timerJob?.cancel()
        prefsRepository.clearBreakTimer()
        prefsRepository.clearActiveTimer()
        val resetSeconds = prefsRepository.state.value.selectedPresetMinutes * 60
        setTimerState(
            AnchorTimerState(
                isRunning = false,
                isPaused = false,
                totalSeconds = resetSeconds,
                remainingSeconds = resetSeconds,
                isRestMode = false,
            ),
        )
        syncRhythmOrStopService()
        onSystemSurfacesSync()
        bannerMessage.value = "5m screen-free rest complete · Ready for your next block"
    }

    private fun syncRhythmOrStopService() {
        val activeRhythm = prefsRepository.findAnyActiveRhythmNow()
        if (activeRhythm != null) {
            onStartRhythmService(activeRhythm.title)
        } else {
            onStopFocusService()
        }
    }

    fun dismissSessionComplete() {
        sessionCompletedMinutes.value = null
        sessionCompletedCalmDigest.value = null
    }

    fun resistImpulse(triggerTag: String, gatewayId: String? = null, packageName: String = "") {
        prefsRepository.recordResistedImpulse(
            triggerTag = triggerTag,
            gatewayId = gatewayId,
            packageName = packageName,
            xpAwarded = 10,
        )
        bannerMessage.value = "Impulse resisted · +10 Clarity XP"
    }

    fun enterMindfullyFiveMinPass(
        triggerTag: String,
        gatewayId: String?,
        intention: String = "",
    ) {
        prefsRepository.recordMindfulPass(
            triggerTag = triggerTag,
            gatewayId = gatewayId,
            minutesDeducted = 5,
            intention = intention,
        )
        bannerMessage.value = "5-minute mindful pass · deducted from daily budget"
    }

    fun addImpulseGateway(
        appName: String,
        dailyOpensLimit: Int,
        packageName: String = "",
        dailyMinutesLimit: Int = 20,
        pauseSeconds: Int = 6,
        scheduleScope: GatewayScheduleScope = GatewayScheduleScope.ALL_DAY,
    ) {
        val added = prefsRepository.addGateway(
            appName = appName,
            opensLimit = dailyOpensLimit,
            packageName = packageName,
            dailyMinutesLimit = dailyMinutesLimit,
            pauseSeconds = pauseSeconds,
            scheduleScope = scheduleScope,
        )
        if (added) {
            bannerMessage.value = "$appName added to Impulse Gateways"
        }
    }

    fun addImpulseGatewaysBatch(
        apps: List<Pair<String, String>>,
        dailyOpensLimit: Int,
        dailyMinutesLimit: Int,
        pauseSeconds: Int,
        scheduleScope: GatewayScheduleScope,
    ) {
        val count = prefsRepository.addGatewaysBatch(
            apps = apps,
            opensLimit = dailyOpensLimit,
            dailyMinutesLimit = dailyMinutesLimit,
            pauseSeconds = pauseSeconds,
            scheduleScope = scheduleScope,
        )
        if (count == 1) {
            bannerMessage.value = "${apps.firstOrNull()?.first ?: "App"} added to Impulse Gateways"
        } else if (count > 1) {
            bannerMessage.value = "$count apps added to Impulse Gateways"
        } else {
            bannerMessage.value = "Free cap reached (3 gateways) or already added"
        }
    }

    fun updateGatewayLimit(gatewayId: String, newLimit: Int) {
        prefsRepository.updateGatewayLimit(gatewayId, newLimit)
    }

    fun updateGatewaySettings(
        gatewayId: String,
        opensLimit: Int,
        dailyMinutesLimit: Int,
        pauseSeconds: Int,
        scheduleScope: GatewayScheduleScope,
    ) {
        prefsRepository.updateGatewaySettings(
            gatewayId = gatewayId,
            opensLimit = opensLimit,
            dailyMinutesLimit = dailyMinutesLimit,
            pauseSeconds = pauseSeconds,
            scheduleScope = scheduleScope,
        )
    }

    fun removeImpulseGateway(gatewayId: String) {
        prefsRepository.removeGateway(gatewayId)
    }

    fun setProUnlocked(unlocked: Boolean) {
        prefsRepository.setProUnlocked(unlocked)
        MonetizationLocator.rewardedAdManager?.updateProStatus(unlocked)
        bannerMessage.value = if (unlocked) {
            "Anchor Pro unlocked (preview toggle)"
        } else {
            "Returned to Free tier (3-app cap)"
        }
    }

    fun restoreStreakShield(viaAd: Boolean = false) {
        val restored = prefsRepository.restoreStreakWithShield(viaAd = viaAd)
        bannerMessage.value = if (restored) {
            "Streak Shield restored · momentum protected"
        } else {
            "Weekly ad-restored shield limit reached (1/1 used). Upgrade to Anchor Pro for unlimited protection."
        }
    }

    fun toggleRhythmEnabled(rhythmId: String, enabled: Boolean): Boolean {
        val allowed = prefsRepository.toggleRhythmEnabled(rhythmId, enabled)
        if (allowed) {
            val item = prefsRepository.state.value.rhythms.firstOrNull { it.id == rhythmId }
            if (enabled && item != null && isRhythmActiveNow(item)) {
                onStartRhythmService(item.title)
            } else if (!enabled && !prefsRepository.isUlyssesPactTimerActiveNow() && !hasAnyActiveRhythmNow()) {
                onStopFocusService()
            }
            onAutomationSchedulesChanged()
        }
        return allowed
    }

    fun updateRhythmDays(rhythmId: String, daysActive: Set<Int>) {
        if (daysActive.isEmpty()) {
            bannerMessage.value = "Keep at least one day selected"
            return
        }
        prefsRepository.updateRhythmDays(rhythmId, daysActive)
        val item = prefsRepository.state.value.rhythms.firstOrNull { it.id == rhythmId }
        if (item != null && item.isEnabled && isRhythmActiveNow(item)) {
            onStartRhythmService(item.title)
        } else if (!prefsRepository.isUlyssesPactTimerActiveNow() && !hasAnyActiveRhythmNow()) {
            onStopFocusService()
        }
        onAutomationSchedulesChanged()
    }

    fun snoozeRhythm30m(
        rhythmId: String,
        useShield: Boolean,
        reflectionNote: String = "",
    ): Boolean {
        val success = prefsRepository.snoozeRhythm30Minutes(
            rhythmId = rhythmId,
            useShield = useShield,
            reflectionNote = reflectionNote,
        )
        if (success) {
            if (!prefsRepository.isUlyssesPactTimerActiveNow() && !hasAnyActiveRhythmNow()) {
                onStopFocusService()
            }
            bannerMessage.value = if (useShield) {
                "Boundary paused for 30 minutes · 1 Streak Shield used"
            } else {
                "Boundary paused for 30 minutes · Reflection logged"
            }
        } else {
            bannerMessage.value = if (useShield) {
                "No Streak Shields remaining this week"
            } else {
                "Write a brief reflection (12+ characters) to pause"
            }
        }
        return success
    }

    fun resumeRhythmSnooze(rhythmId: String) {
        prefsRepository.resumeSnoozedRhythm(rhythmId)
        val item = prefsRepository.state.value.rhythms.firstOrNull { it.id == rhythmId }
        if (item != null && item.isEnabled && isRhythmActiveNow(item)) {
            onStartRhythmService(item.title)
        }
        bannerMessage.value = "Attention Rhythm resumed"
    }

    fun setSoundscapeVolume(volume: Float) {
        prefsRepository.setSoundscapeVolume(volume)
    }

    fun setAutoStartScreenFreeRest(enabled: Boolean) {
        prefsRepository.setAutoStartScreenFreeRest(enabled)
        bannerMessage.value = if (enabled) {
            "5m screen-free rest will follow 25m/45m focus blocks"
        } else {
            "Auto-start screen-free rest turned off"
        }
    }

    fun setPreRhythmWarningEnabled(enabled: Boolean) {
        prefsRepository.setPreRhythmWarningEnabled(enabled)
        onAutomationSchedulesChanged()
        bannerMessage.value = if (enabled) {
            "5-minute pre-rhythm warnings enabled"
        } else {
            "Pre-rhythm warnings turned off"
        }
    }

    fun setSundayDigestEnabled(enabled: Boolean) {
        prefsRepository.setSundayDigestEnabled(enabled)
        onAutomationSchedulesChanged()
        bannerMessage.value = if (enabled) {
            "Weekly Sunday Reflection Digest scheduled for 7:00 PM"
        } else {
            "Weekly Sunday Reflection Digest turned off"
        }
    }

    fun saveRhythm(item: AttentionRhythmItem): Boolean {
        val allowed = prefsRepository.addOrUpdateRhythm(item)
        if (allowed) {
            bannerMessage.value = "${item.title} saved"
            if (item.isEnabled && isRhythmActiveNow(item)) {
                onStartRhythmService(item.title)
            } else if (!prefsRepository.isUlyssesPactTimerActiveNow() && !hasAnyActiveRhythmNow()) {
                onStopFocusService()
            }
            onAutomationSchedulesChanged()
        }
        return allowed
    }

    fun addBlueprint(blueprint: PsychologyBlueprint): Boolean {
        val item = blueprint.toRhythmItem("rhythm_${blueprint.id}_${System.currentTimeMillis()}")
        val allowed = prefsRepository.addBlueprintRhythm(item)
        if (allowed) {
            bannerMessage.value = "${blueprint.title} added"
            if (item.isEnabled && isRhythmActiveNow(item)) {
                onStartRhythmService(item.title)
            }
            onAutomationSchedulesChanged()
        }
        return allowed
    }

    fun deleteRhythm(rhythmId: String) {
        prefsRepository.deleteRhythm(rhythmId)
        if (!prefsRepository.isUlyssesPactTimerActiveNow() && !hasAnyActiveRhythmNow()) {
            onStopFocusService()
        }
        onAutomationSchedulesChanged()
        bannerMessage.value = "Attention Rhythm removed"
    }

    private fun isRhythmActiveNow(item: AttentionRhythmItem): Boolean {
        return prefsRepository.isRhythmWithinWindowNow(item)
    }

    private fun hasAnyActiveRhythmNow(): Boolean {
        return prefsRepository.findAnyActiveRhythmNow() != null
    }

    fun updateDisplayName(newName: String) {
        prefsRepository.updateDisplayName(newName)
        bannerMessage.value = "Display name updated"
    }

    fun linkWithGoogle() {
        if (_isAuthBusy.value) return
        _isAuthBusy.value = true
        viewModelScope.launch {
            val result = authRepository.linkWithGoogle(prefsRepository.state.value.displayName)
            result.onSuccess { profile ->
                prefsRepository.linkGoogleAccount(profile.displayName, profile.email)
                bannerMessage.value = "Linked ${profile.email} — progress preserved"
            }.onFailure {
                bannerMessage.value = "Unable to link Google account right now"
            }
            _isAuthBusy.value = false
        }
    }

    fun signOutGoogleAccount() {
        if (_isAuthBusy.value) return
        _isAuthBusy.value = true
        viewModelScope.launch {
            authRepository.signOut()
            prefsRepository.signOutGoogleAccount()
            bannerMessage.value = "Signed out — local Guest progress preserved"
            _isAuthBusy.value = false
        }
    }

    fun recordPartnerInviteSent() {
        prefsRepository.recordPartnerInviteSent()
    }

    fun pairAccountabilityPartner(codeInput: String): Result<String> {
        val result = prefsRepository.pairAccountabilityPartner(codeInput)
        result.onSuccess { pairedCode ->
            bannerMessage.value = "Paired with accountability partner $pairedCode"
        }.onFailure { err ->
            bannerMessage.value = err.message ?: "Enter an 8-character Pact Code like ANC-4829"
        }
        return result
    }

    fun unpairAccountabilityPartner() {
        prefsRepository.unpairAccountabilityPartner()
        bannerMessage.value = "Accountability partner unpaired"
    }

    fun awardRoomCompletionXp(roomTitle: String) {
        prefsRepository.awardRoomCompletionXp(roomTitle = roomTitle, durationMinutes = 30, xpAwarded = 25)
        bannerMessage.value = "Session Complete · +25 Clarity XP"
    }

    fun showOverlay(overlay: ActiveInterceptionOverlay) {
        val resolvedOverlay = if (overlay is ActiveInterceptionOverlay.BreathPacer) {
            val pkgKey = overlay.gateway.packageName.ifBlank { overlay.gateway.id }
            val openNum = prefsRepository.incrementDailyInterceptCount(pkgKey)
            val customPause = overlay.gateway.pauseSeconds.coerceAtLeast(6)
            val pauseSec = maxOf(customPause, prefsRepository.pauseSecondsForDailyCount(openNum))
            overlay.copy(
                dailyOpenNumber = openNum,
                pauseDurationSeconds = if (overlay.gateway.pauseSeconds != 6) customPause else pauseSec,
            )
        } else {
            overlay
        }
        _activeOverlay.value = resolvedOverlay
    }

    fun dismissOverlay() {
        _activeOverlay.value = null
    }

    fun showBanner(message: String) {
        bannerMessage.value = message
    }

    fun syncDarkThemeSnapshot(isDark: Boolean) {
        prefsRepository.setDarkThemeSnapshot(isDark)
    }

    fun recordAccessibilityDisclosureAccepted() {
        prefsRepository.recordAccessibilityDisclosureAccepted()
    }

    fun exportBackupJson(): String = prefsRepository.exportBackupJson()

    fun importBackupJson(rawJson: String): Result<Unit> = prefsRepository.importBackupJson(rawJson)

    fun syncFromSystemState() {
        prefsRepository.reloadFromPrefs()
        if (prefsRepository.consumeEmergencyBreakFromService()) {
            timerJob?.cancel()
            FocusSoundscapeEngine.stop()
            val calmDigest = prefsRepository.consumeHeldNotificationDigest()
            val resetSeconds = prefsRepository.state.value.selectedPresetMinutes * 60
            setTimerState(
                AnchorTimerState(
                    isRunning = false,
                    isPaused = false,
                    totalSeconds = resetSeconds,
                    remainingSeconds = resetSeconds,
                ),
            )
            bannerMessage.value = if (calmDigest != null) {
                "Session unlocked from overlay · ${calmDigest.summaryText}"
            } else {
                "Session unlocked from overlay. Be kind and reset when ready."
            }
        } else {
            restoreActiveTimerIfNeeded()
        }
        onSystemSurfacesSync()
    }

    fun dismissBanner() {
        bannerMessage.value = null
    }

    override fun onCleared() {
        FocusSoundscapeEngine.stop()
        super.onCleared()
    }

    class Factory(
        private val repository: AnchorRepository,
        private val prefsRepository: AnchorPrefsRepository,
        private val onStartUlyssesService: () -> Unit = {},
        private val onStartRhythmService: (String) -> Unit = {},
        private val onStopFocusService: () -> Unit = {},
        private val onSessionCompletedNotification: (durationMinutes: Int, wasUlyssesPact: Boolean, xpAwarded: Int) -> Unit = { _, _, _ -> },
        private val onSystemSurfacesSync: () -> Unit = {},
        private val onAutomationSchedulesChanged: () -> Unit = {},
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnchorViewModel(
                repository = repository,
                prefsRepository = prefsRepository,
                onStartUlyssesService = onStartUlyssesService,
                onStartRhythmService = onStartRhythmService,
                onStopFocusService = onStopFocusService,
                onSessionCompletedNotification = onSessionCompletedNotification,
                onSystemSurfacesSync = onSystemSurfacesSync,
                onAutomationSchedulesChanged = onAutomationSchedulesChanged,
            ) as T
        }
    }
}

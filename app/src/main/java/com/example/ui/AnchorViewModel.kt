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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AnchorTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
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
    private val onSessionCompletedNotification: (durationMinutes: Int, wasUlyssesPact: Boolean) -> Unit = { _, _ -> },
) : ViewModel() {

    private val initialPreset = prefsRepository.state.value.selectedPresetMinutes
    private val timerState = MutableStateFlow(
        AnchorTimerState(
            totalSeconds = initialPreset * 60,
            remainingSeconds = initialPreset * 60,
        ),
    )
    private val bannerMessage = MutableStateFlow<String?>(null)
    private val sessionCompletedMinutes = MutableStateFlow<Int?>(null)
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
    }

    val uiState: StateFlow<AnchorUiState> = combine(
        repository.userPreferences,
        prefsRepository.state,
        repository.attentionRhythms,
        combine(
            sessionCompletedMinutes,
            sessionCompletedCalmDigest,
            timerState,
            bannerMessage,
            isSeeded,
        ) { completed, calmDigest, timer, banner, seeded ->
            MetaUiState(completed, calmDigest, timer, banner, seeded)
        },
    ) { prefs, interactive, rhythms, meta ->
        AnchorUiState(
            isInitialized = meta.seeded,
            preferences = prefs,
            interactive = interactive,
            attentionRhythms = rhythms,
            timerState = meta.timer,
            sessionCompletedDurationMinutes = meta.completedMinutes,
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
        val calmDigest: CalmDigestSummary?,
        val timer: AnchorTimerState,
        val banner: String?,
        val seeded: Boolean,
    )

    fun completeOnboarding(budgetMinutes: Int, primaryTrigger: String) {
        viewModelScope.launch {
            repository.completeOnboarding(budgetMinutes, primaryTrigger)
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
        timerState.value = AnchorTimerState(
            isRunning = false,
            isPaused = false,
            totalSeconds = seconds,
            remainingSeconds = seconds,
        )
    }

    fun setUlyssesPactEnabled(enabled: Boolean) {
        if (timerState.value.isActive) return
        prefsRepository.setUlyssesPactEnabled(enabled)
    }

    fun setUlyssesFrictionLevel(level: UlyssesFrictionLevel) {
        if (timerState.value.isActive) return
        prefsRepository.setUlyssesFrictionLevel(level)
    }

    fun startOrResumeTimer() {
        val current = timerState.value
        if (current.isRunning) return
        val startingSeconds = if (current.remainingSeconds <= 0) {
            prefsRepository.state.value.selectedPresetMinutes * 60
        } else {
            current.remainingSeconds
        }
        val total = if (current.remainingSeconds <= 0) startingSeconds else current.totalSeconds
        timerState.value = AnchorTimerState(
            isRunning = true,
            isPaused = false,
            totalSeconds = total,
            remainingSeconds = startingSeconds,
        )
        prefsRepository.clearBreakTimer()
        prefsRepository.syncActiveTimer(
            isRunning = true,
            isPaused = false,
            totalSeconds = total,
            remainingSeconds = startingSeconds,
        )
        onStartUlyssesService()
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (timerState.value.remainingSeconds > 0 && timerState.value.isRunning) {
                delay(1_000L)
                val updated = (timerState.value.remainingSeconds - 1).coerceAtLeast(0)
                timerState.value = timerState.value.copy(remainingSeconds = updated)
                if (updated == 0) {
                    completeSessionAndAwardXp()
                }
            }
        }
    }

    fun startFocusSessionForDuration(minutes: Int) {
        val coerced = minutes.coerceIn(1, 180)
        val isCustom = coerced !in setOf(25, 45, 90)
        prefsRepository.selectPreset(coerced, isCustom = isCustom)
        val total = coerced * 60
        timerState.value = AnchorTimerState(
            isRunning = true,
            isPaused = false,
            totalSeconds = total,
            remainingSeconds = total,
        )
        prefsRepository.clearBreakTimer()
        prefsRepository.syncActiveTimer(
            isRunning = true,
            isPaused = false,
            totalSeconds = total,
            remainingSeconds = total,
        )
        onStartUlyssesService()
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (timerState.value.remainingSeconds > 0 && timerState.value.isRunning) {
                delay(1_000L)
                val updated = (timerState.value.remainingSeconds - 1).coerceAtLeast(0)
                timerState.value = timerState.value.copy(remainingSeconds = updated)
                if (updated == 0) {
                    completeSessionAndAwardXp()
                }
            }
        }
    }

    fun pauseTimer() {
        if (prefsRepository.state.value.ulyssesPactEnabled) return
        timerJob?.cancel()
        FocusSoundscapeEngine.stop()
        val current = timerState.value
        timerState.value = current.copy(isRunning = false, isPaused = true)
        prefsRepository.syncActiveTimer(
            isRunning = false,
            isPaused = true,
            totalSeconds = current.totalSeconds,
            remainingSeconds = current.remainingSeconds,
        )
        syncRhythmOrStopService()
    }

    fun emergencyBreakTimer() {
        timerJob?.cancel()
        FocusSoundscapeEngine.stop()
        val resetSeconds = prefsRepository.state.value.selectedPresetMinutes * 60
        timerState.value = AnchorTimerState(
            isRunning = false,
            isPaused = false,
            totalSeconds = resetSeconds,
            remainingSeconds = resetSeconds,
        )
        val calmDigest = prefsRepository.consumeHeldNotificationDigest()
        prefsRepository.clearActiveTimer()
        syncRhythmOrStopService()
        bannerMessage.value = if (calmDigest != null) {
            "Session unlocked early · ${calmDigest.summaryText}"
        } else {
            "Session unlocked early. Be kind and reset when ready."
        }
    }

    private fun completeSessionAndAwardXp() {
        timerJob?.cancel()
        FocusSoundscapeEngine.stop()
        val interactive = prefsRepository.state.value
        val duration = interactive.selectedPresetMinutes
        prefsRepository.completeFocusSession(
            durationMinutes = duration,
            wasUlyssesPact = interactive.ulyssesPactEnabled,
            xpAwarded = 25,
        )
        val resetSeconds = duration * 60
        timerState.value = AnchorTimerState(
            isRunning = false,
            isPaused = false,
            totalSeconds = resetSeconds,
            remainingSeconds = resetSeconds,
        )
        val calmDigest = prefsRepository.consumeHeldNotificationDigest()
        prefsRepository.clearActiveTimer()
        syncRhythmOrStopService()
        onSessionCompletedNotification(duration, interactive.ulyssesPactEnabled)
        sessionCompletedCalmDigest.value = calmDigest
        sessionCompletedMinutes.value = duration
        bannerMessage.value = "Anchor complete · +25 Clarity XP awarded"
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

    fun resistImpulse(triggerTag: String, gatewayId: String? = null) {
        prefsRepository.recordResistedImpulse(triggerTag, gatewayId, xpAwarded = 15)
        bannerMessage.value = "Impulse resisted · +15 Clarity XP"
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

    fun addImpulseGateway(appName: String, dailyOpensLimit: Int, packageName: String = "") {
        val added = prefsRepository.addGateway(
            appName = appName,
            opensLimit = dailyOpensLimit,
            packageName = packageName,
        )
        if (added) {
            bannerMessage.value = "$appName added to Impulse Gateways"
        }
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
        if (!allowed) {
            bannerMessage.value = "Free tier supports 1 active Rhythm. Unlock Pro for unlimited schedules."
        } else {
            val item = prefsRepository.state.value.rhythms.firstOrNull { it.id == rhythmId }
            if (enabled && item != null && isRhythmActiveNow(item)) {
                onStartRhythmService(item.title)
            } else if (!enabled && !prefsRepository.isUlyssesPactTimerActiveNow() && !hasAnyActiveRhythmNow()) {
                onStopFocusService()
            }
        }
        return allowed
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
        } else {
            bannerMessage.value = "Free tier supports 1 active Rhythm. Unlock Pro to activate more."
        }
        return allowed
    }

    fun addBlueprint(blueprint: PsychologyBlueprint): Boolean {
        val item = blueprint.toRhythmItem("rhythm_${blueprint.id}_${System.currentTimeMillis()}")
        val allowed = prefsRepository.addOrUpdateRhythm(item)
        if (allowed) {
            bannerMessage.value = "${blueprint.title} added"
            if (item.isEnabled && isRhythmActiveNow(item)) {
                onStartRhythmService(item.title)
            }
        } else {
            bannerMessage.value = "Free tier supports 1 active Rhythm. Unlock Pro to add blueprints."
        }
        return allowed
    }

    fun deleteRhythm(rhythmId: String) {
        prefsRepository.deleteRhythm(rhythmId)
        if (!prefsRepository.isUlyssesPactTimerActiveNow() && !hasAnyActiveRhythmNow()) {
            onStopFocusService()
        }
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

    fun showOverlay(overlay: ActiveInterceptionOverlay) {
        val resolvedOverlay = if (overlay is ActiveInterceptionOverlay.BreathPacer) {
            val pkgKey = overlay.gateway.packageName.ifBlank { overlay.gateway.id }
            val openNum = prefsRepository.incrementDailyInterceptCount(pkgKey)
            val pauseSec = prefsRepository.pauseSecondsForDailyCount(openNum)
            overlay.copy(
                dailyOpenNumber = openNum,
                pauseDurationSeconds = pauseSec,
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

    fun syncFromSystemState() {
        prefsRepository.reloadFromPrefs()
        if (prefsRepository.consumeEmergencyBreakFromService()) {
            timerJob?.cancel()
            FocusSoundscapeEngine.stop()
            val calmDigest = prefsRepository.consumeHeldNotificationDigest()
            val resetSeconds = prefsRepository.state.value.selectedPresetMinutes * 60
            timerState.value = AnchorTimerState(
                isRunning = false,
                isPaused = false,
                totalSeconds = resetSeconds,
                remainingSeconds = resetSeconds,
            )
            bannerMessage.value = if (calmDigest != null) {
                "Session unlocked from overlay · ${calmDigest.summaryText}"
            } else {
                "Session unlocked from overlay. Be kind and reset when ready."
            }
        }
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
        private val onSessionCompletedNotification: (durationMinutes: Int, wasUlyssesPact: Boolean) -> Unit = { _, _ -> },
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
            ) as T
        }
    }
}

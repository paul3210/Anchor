package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import com.example.data.local.AnchorPrefsRepository
import com.example.data.local.AttentionRhythmItem
import com.example.data.local.UlyssesFrictionLevel
import com.example.data.usage.UsageStatsHelper
import com.example.notifications.DoomscrollNotifier
import com.example.ui.overlays.ActiveInterceptionOverlay
import com.example.ui.overlays.navigateToAndroidHome

/**
 * Monitors foreground app transitions (TYPE_WINDOW_STATE_CHANGED) to enforce
 * Rule A (Active Ulysses Pact / Attention Rhythm), Rule B (Impulse Gateway under limit),
 * Rule C (Impulse Gateway limit reached), and the 45-minute Doomscroll Pattern Interrupter.
 *
 * Strictly renders ONLY the single WindowManager Compose overlay (TYPE_APPLICATION_OVERLAY)
 * and never starts MainActivity from AccessibilityService.
 */
class AnchorAccessibilityService : AccessibilityService() {

    private lateinit var prefsRepository: AnchorPrefsRepository
    private lateinit var overlayManager: OverlayManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var trackedPackage: String? = null
    private var trackedAppLabel: String? = null
    private var trackedStartTimeMs: Long = 0L
    private var doomscrollAlertSentForSession: Boolean = false
    private var lastRestrictedPackage: String? = null
    private val passReminderRunnables = mutableMapOf<String, Pair<Long, Runnable>>()

    private val doomscrollCheckRunnable = object : Runnable {
        override fun run() {
            val pkg = trackedPackage ?: return
            val label = trackedAppLabel ?: pkg
            val elapsedMs = System.currentTimeMillis() - trackedStartTimeMs
            if (elapsedMs >= DOOMSCROLL_THRESHOLD_MS && !doomscrollAlertSentForSession) {
                doomscrollAlertSentForSession = true
                DoomscrollNotifier.sendGentleCheckIn(
                    context = applicationContext,
                    appName = label,
                    continuousMinutes = 45,
                )
            } else if (!doomscrollAlertSentForSession) {
                mainHandler.postDelayed(this, CHECK_INTERVAL_MS)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = (serviceInfo ?: AccessibilityServiceInfo()).apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOWS_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            notificationTimeout = 100
        }
        prefsRepository = AnchorPrefsRepository(applicationContext)
        overlayManager = OverlayManager(applicationContext)
        DoomscrollNotifier.ensureChannel(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            return
        }

        val isPipWindowChange = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED &&
            (event.windowChanges and AccessibilityEvent.WINDOWS_CHANGE_PIP) != 0

        val rawPkgName = event.packageName?.toString()?.takeIf { it.isNotBlank() }
        val pkgName = when {
            rawPkgName != null && !shouldIgnorePackage(rawPkgName) -> rawPkgName
            isPipWindowChange -> lastRestrictedPackage
            else -> return
        } ?: return

        prefsRepository.reloadFromPrefs()
        val appLabel = resolveAppLabel(pkgName)
        val isUlyssesTimerActive = prefsRepository.isUlyssesPactTimerActiveNow()
        val activeScheduleRhythm = prefsRepository.findAnyActiveRhythmNow()
        val state = prefsRepository.state.value

        // Settings Tamper Shield: cover com.android.settings during an active Ulysses Pact
        // or active Attention Rhythm schedule so permissions cannot be revoked mid-session.
        if (pkgName == SETTINGS_PACKAGE_NAME) {
            if (!isUlyssesTimerActive && activeScheduleRhythm == null) {
                overlayManager.dismiss()
                resetDoomscrollTracking()
                return
            }
            if (overlayManager.isShowing && overlayManager.activePackageName == pkgName) {
                return
            }
            if (!BlockerPermissionHelper.isOverlayPermissionGranted(applicationContext)) {
                return
            }

            val effectiveFriction = when {
                isUlyssesTimerActive -> state.ulyssesFrictionLevel
                activeScheduleRhythm?.frictionLevel == AttentionRhythmItem.FRICTION_ULYSSES ->
                    UlyssesFrictionLevel.STRICT
                else -> UlyssesFrictionLevel.MINDFUL
            }
            val remainingProvider: () -> Int = {
                prefsRepository.reloadFromPrefs()
                if (prefsRepository.isUlyssesPactTimerActiveNow()) {
                    prefsRepository.remainingTimerSecondsNow()
                } else {
                    prefsRepository.findAnyActiveRhythmNow()
                        ?.let { prefsRepository.remainingRhythmSeconds(it) }
                        ?: 0
                }
            }

            overlayManager.show(
                targetPackageName = pkgName,
                overlay = ActiveInterceptionOverlay.UlyssesFocus(targetAppName = "Device Settings"),
                initialRemainingSeconds = remainingProvider(),
                remainingSecondsProvider = remainingProvider,
                focusIntegrityStreak = state.focusIntegrityStreak,
                ulyssesFrictionLevel = effectiveFriction,
                initialTrigger = state.activeTriggerTag,
                isDarkTheme = prefsRepository.isDarkThemeSnapshot(),
                onReturnToFocusHome = { performHomeAction() },
                onEmergencyBreakConfirmed = {
                    prefsRepository.emergencyBreakFromService()
                    if (!isUlyssesTimerActive && activeScheduleRhythm != null) {
                        performHomeAction()
                    }
                },
                    onStepBackWithXp = { triggerTag, gatewayId ->
                        prefsRepository.recordResistedImpulse(triggerTag, gatewayId, xpAwarded = 15)
                        performHomeAction()
                    },
                    onGrantFiveMinPass = { _, _, _ -> performHomeAction() },
                    onDismissRequested = { performHomeAction() },
                )
            return
        }

        val gateway = prefsRepository.findGatewayForApp(pkgName, appLabel)
        val activeRhythm = prefsRepository.findActiveRhythmForApp(appLabel, pkgName)
        val isTrackedSocial = prefsRepository.isTrackedSocialPackage(pkgName, appLabel)
        val isRestrictedByTimer = isUlyssesTimerActive && (gateway != null || activeRhythm != null || isTrackedSocial)

        // Track the most recent restricted package so PiP / multi-window shifts (WINDOWS_CHANGE_PIP)
        // can immediately re-intercept even when Android omits the PiP event's packageName.
        if (gateway != null || activeRhythm != null || isTrackedSocial) {
            lastRestrictedPackage = pkgName
        }

        // Check SharedPreferences BEFORE evaluating restricted apps:
        // if a break timer is active OR the foreground package has an unexpired 5m Mindful Pass,
        // remove any active overlay and immediately return.
        if (prefsRepository.isBreakTimerActiveNow() ||
            prefsRepository.hasActivePassForPackage(pkgName, appLabel)
        ) {
            val activeExpiry = prefsRepository.getPassExpiryTimestampForPackage(pkgName, appLabel)
            if (activeExpiry > System.currentTimeMillis() && !isUlyssesTimerActive) {
                val scheduled = passReminderRunnables[pkgName]
                if (scheduled == null || scheduled.first != activeExpiry) {
                    val remainingToWarningMs = activeExpiry - 60_000L - System.currentTimeMillis()
                    if (remainingToWarningMs > 0L) {
                        scheduleMindfulPassReminder(
                            packageName = pkgName,
                            appLabel = appLabel,
                            intention = prefsRepository.getPassIntentionForPackage(pkgName, appLabel),
                            delayMs = remainingToWarningMs,
                        )
                    }
                }
            }
            overlayManager.dismiss()
            resetDoomscrollTracking()
            return
        }

        // Avoid re-evaluating when an overlay is already visible for this package.
        if (overlayManager.isShowing && overlayManager.activePackageName == pkgName) {
            return
        }

        // Track continuous foreground time for 45-minute Doomscroll Pattern Interrupter
        if (isTrackedSocial) {
            if (trackedPackage != pkgName) {
                trackedPackage = pkgName
                trackedAppLabel = appLabel
                trackedStartTimeMs = System.currentTimeMillis()
                doomscrollAlertSentForSession = false
                mainHandler.removeCallbacks(doomscrollCheckRunnable)
                mainHandler.postDelayed(doomscrollCheckRunnable, CHECK_INTERVAL_MS)
            }
        } else {
            resetDoomscrollTracking()
        }

        if (!BlockerPermissionHelper.isOverlayPermissionGranted(applicationContext)) {
            return
        }

        // Rule A — Active Ulysses Pact or Active Attention Rhythm
        if (isRestrictedByTimer || activeRhythm != null) {
            val effectiveFriction = when {
                isUlyssesTimerActive -> state.ulyssesFrictionLevel
                activeRhythm?.frictionLevel == AttentionRhythmItem.FRICTION_ULYSSES ->
                    UlyssesFrictionLevel.STRICT
                else -> UlyssesFrictionLevel.MINDFUL
            }
            val remainingProvider: () -> Int = {
                prefsRepository.reloadFromPrefs()
                if (prefsRepository.isUlyssesPactTimerActiveNow()) {
                    prefsRepository.remainingTimerSecondsNow()
                } else {
                    activeRhythm?.let { prefsRepository.remainingRhythmSeconds(it) } ?: 0
                }
            }
            val initialRemaining = remainingProvider()

            overlayManager.show(
                targetPackageName = pkgName,
                overlay = ActiveInterceptionOverlay.UlyssesFocus(targetAppName = appLabel),
                initialRemainingSeconds = initialRemaining,
                remainingSecondsProvider = remainingProvider,
                focusIntegrityStreak = state.focusIntegrityStreak,
                ulyssesFrictionLevel = effectiveFriction,
                initialTrigger = state.activeTriggerTag,
                isDarkTheme = prefsRepository.isDarkThemeSnapshot(),
                onReturnToFocusHome = { performHomeAction() },
                onEmergencyBreakConfirmed = { prefsRepository.emergencyBreakFromService() },
                onStepBackWithXp = { triggerTag, gatewayId ->
                    prefsRepository.recordResistedImpulse(
                        triggerTag = triggerTag,
                        gatewayId = gatewayId,
                        packageName = pkgName,
                        xpAwarded = 10,
                    )
                    performHomeAction()
                },
                onGrantFiveMinPass = { triggerTag, gatewayId, intention ->
                    prefsRepository.recordMindfulPass(
                        triggerTag = triggerTag,
                        gatewayId = gatewayId,
                        minutesDeducted = 5,
                        packageName = pkgName,
                        intention = intention,
                    )
                    scheduleMindfulPassReminder(
                        packageName = pkgName,
                        appLabel = appLabel,
                        intention = intention,
                    )
                },
                onDismissRequested = { performHomeAction() },
            )
            return
        }

        if (gateway == null) {
            if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                overlayManager.dismiss()
            }
            return
        }

        // Prevent accidental double-tap re-triggering for 60s after user taps "Step Back"
        if (prefsRepository.hasStepBackCooldownForPackage(pkgName, appLabel)) {
            overlayManager.dismiss()
            return
        }

        // Respect gateway schedule scope (All Day / Focus Sessions Only / Outside Work Hours)
        if (!prefsRepository.isGatewayActiveUnderSchedule(gateway)) {
            if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                overlayManager.dismiss()
            }
            return
        }

        val cooldownEndTimestamp = prefsRepository.getCooldownEndTimestampForPackage(pkgName, appLabel)

        // Mandatory 15-minute pass cool-down lockout (after 5-minute Mindful Pass expires)
        if (cooldownEndTimestamp > System.currentTimeMillis()) {
            if (!overlayManager.canAcceptNewOverlay(pkgName)) return
            val openNumber = prefsRepository.incrementDailyInterceptCount(gateway.packageName.ifBlank { pkgName })
            val pauseSeconds = resolveGatewayPauseSeconds(gateway.pauseSeconds, openNumber)
            overlayManager.show(
                targetPackageName = pkgName,
                overlay = ActiveInterceptionOverlay.BreathPacer(
                    gateway = gateway,
                    cooldownEndTimestampMs = cooldownEndTimestamp,
                    dailyOpenNumber = openNumber,
                    pauseDurationSeconds = pauseSeconds,
                ),
                initialRemainingSeconds = 0,
                remainingSecondsProvider = { 0 },
                focusIntegrityStreak = state.focusIntegrityStreak,
                ulyssesFrictionLevel = UlyssesFrictionLevel.MINDFUL,
                initialTrigger = state.activeTriggerTag,
                isDarkTheme = prefsRepository.isDarkThemeSnapshot(),
                onReturnToFocusHome = { performHomeAction() },
                onEmergencyBreakConfirmed = {},
                onStepBackWithXp = { triggerTag, gatewayId ->
                    prefsRepository.recordResistedImpulse(
                        triggerTag = triggerTag,
                        gatewayId = gatewayId,
                        packageName = pkgName,
                        xpAwarded = 10,
                    )
                    performHomeAction()
                },
                onGrantFiveMinPass = { triggerTag, gatewayId, intention ->
                    prefsRepository.recordMindfulPass(
                        triggerTag = triggerTag,
                        gatewayId = gatewayId,
                        minutesDeducted = 5,
                        packageName = pkgName,
                        intention = intention,
                    )
                    scheduleMindfulPassReminder(
                        packageName = pkgName,
                        appLabel = appLabel,
                        intention = intention,
                    )
                },
                onDismissRequested = { performHomeAction() },
            )
            return
        }

        val dailyTimeCapReached = gateway.dailyMinutesLimit > 0 &&
            UsageStatsHelper.getTodayUsageMinutesForPackage(applicationContext, pkgName) >= gateway.dailyMinutesLimit

        // Rule C — Impulse Gateway App (Daily Open or Time Limit Reached)
        if (gateway.isLimitReached || dailyTimeCapReached) {
            overlayManager.show(
                targetPackageName = pkgName,
                overlay = ActiveInterceptionOverlay.LimitReachedCoolOff(gateway = gateway),
                initialRemainingSeconds = 0,
                remainingSecondsProvider = { 0 },
                focusIntegrityStreak = state.focusIntegrityStreak,
                ulyssesFrictionLevel = UlyssesFrictionLevel.MINDFUL,
                initialTrigger = state.activeTriggerTag,
                isDarkTheme = prefsRepository.isDarkThemeSnapshot(),
                onReturnToFocusHome = { performHomeAction() },
                onEmergencyBreakConfirmed = {},
                onStepBackWithXp = { triggerTag, gatewayId ->
                    prefsRepository.recordResistedImpulse(
                        triggerTag = triggerTag,
                        gatewayId = gatewayId,
                        packageName = pkgName,
                        xpAwarded = 10,
                    )
                    performHomeAction()
                },
                onGrantFiveMinPass = { triggerTag, gatewayId, intention ->
                    prefsRepository.recordMindfulPass(
                        triggerTag = triggerTag,
                        gatewayId = gatewayId,
                        minutesDeducted = 5,
                        packageName = pkgName,
                        intention = intention,
                    )
                    scheduleMindfulPassReminder(
                        packageName = pkgName,
                        appLabel = appLabel,
                        intention = intention,
                    )
                },
                onDismissRequested = { performHomeAction() },
            )
            return
        }

        // Rule B — Impulse Gateway App (Under Daily Limit)
        if (!overlayManager.canAcceptNewOverlay(pkgName)) return
        val openNumber = prefsRepository.incrementDailyInterceptCount(gateway.packageName.ifBlank { pkgName })
        val pauseSeconds = resolveGatewayPauseSeconds(gateway.pauseSeconds, openNumber)
        overlayManager.show(
            targetPackageName = pkgName,
            overlay = ActiveInterceptionOverlay.BreathPacer(
                gateway = gateway,
                cooldownEndTimestampMs = 0L,
                dailyOpenNumber = openNumber,
                pauseDurationSeconds = pauseSeconds,
            ),
            initialRemainingSeconds = 0,
            remainingSecondsProvider = { 0 },
            focusIntegrityStreak = state.focusIntegrityStreak,
            ulyssesFrictionLevel = UlyssesFrictionLevel.MINDFUL,
            initialTrigger = state.activeTriggerTag,
            isDarkTheme = prefsRepository.isDarkThemeSnapshot(),
            onReturnToFocusHome = { performHomeAction() },
            onEmergencyBreakConfirmed = {},
            onStepBackWithXp = { triggerTag, gatewayId ->
                prefsRepository.recordResistedImpulse(
                    triggerTag = triggerTag,
                    gatewayId = gatewayId,
                    packageName = pkgName,
                    xpAwarded = 10,
                )
                performHomeAction()
            },
            onGrantFiveMinPass = { triggerTag, gatewayId, intention ->
                prefsRepository.recordMindfulPass(
                    triggerTag = triggerTag,
                    gatewayId = gatewayId,
                    minutesDeducted = 5,
                    packageName = pkgName,
                    intention = intention,
                )
                scheduleMindfulPassReminder(
                    packageName = pkgName,
                    appLabel = appLabel,
                    intention = intention,
                )
            },
            onDismissRequested = { performHomeAction() },
        )
    }

    private fun resolveGatewayPauseSeconds(configuredPauseSeconds: Int, openNumber: Int): Int {
        val base = configuredPauseSeconds.coerceAtLeast(6)
        return if (base != 6) base else prefsRepository.pauseSecondsForDailyCount(openNumber)
    }

    private fun scheduleMindfulPassReminder(
        packageName: String,
        appLabel: String,
        intention: String,
        delayMs: Long = MINDFUL_PASS_REMINDER_DELAY_MS,
    ) {
        val expectedExpiryMs = prefsRepository.getPassExpiryTimestampForPackage(packageName, appLabel)
        if (expectedExpiryMs <= System.currentTimeMillis()) return

        passReminderRunnables.remove(packageName)?.second?.let { mainHandler.removeCallbacks(it) }

        val runnable = Runnable {
            passReminderRunnables.remove(packageName)
            prefsRepository.reloadFromPrefs()
            val currentExpiryMs = prefsRepository.getPassExpiryTimestampForPackage(packageName, appLabel)
            if (currentExpiryMs > System.currentTimeMillis() &&
                currentExpiryMs == expectedExpiryMs &&
                !prefsRepository.isUlyssesPactTimerActiveNow()
            ) {
                val resolvedIntention = intention.trim()
                    .ifBlank { prefsRepository.getPassIntentionForPackage(packageName, appLabel) }
                DoomscrollNotifier.sendMindfulPassOneMinuteWarning(
                    context = applicationContext,
                    intention = resolvedIntention,
                )
            }
        }
        passReminderRunnables[packageName] = expectedExpiryMs to runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun clearPassReminderCallbacks() {
        passReminderRunnables.values.forEach { (_, runnable) ->
            mainHandler.removeCallbacks(runnable)
        }
        passReminderRunnables.clear()
    }

    private fun performHomeAction() {
        lastRestrictedPackage = null
        val handled = performGlobalAction(GLOBAL_ACTION_HOME)
        if (!handled) {
            navigateToAndroidHome(applicationContext)
        }
    }

    override fun onInterrupt() {
        overlayManager.dismiss()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        resetDoomscrollTracking()
        clearPassReminderCallbacks()
        if (::overlayManager.isInitialized) {
            overlayManager.dismiss()
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        resetDoomscrollTracking()
        clearPassReminderCallbacks()
        if (::overlayManager.isInitialized) {
            overlayManager.dismiss()
        }
        super.onDestroy()
    }

    private fun resetDoomscrollTracking() {
        trackedPackage = null
        trackedAppLabel = null
        trackedStartTimeMs = 0L
        doomscrollAlertSentForSession = false
        mainHandler.removeCallbacks(doomscrollCheckRunnable)
    }

    private fun shouldIgnorePackage(pkgName: String): Boolean {
        if (pkgName == applicationContext.packageName) return true
        if (pkgName == "com.android.systemui") return true
        if (pkgName.contains("inputmethod", ignoreCase = true)) return true
        if (pkgName.contains("keyboard", ignoreCase = true)) return true
        if (isHomeLauncher(pkgName)) return true
        return false
    }

    private fun isHomeLauncher(pkgName: String): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = runCatching {
            packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        val defaultLauncher = resolveInfo?.activityInfo?.packageName
        return pkgName == defaultLauncher
    }

    private fun resolveAppLabel(pkgName: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(pkgName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkgName.substringAfterLast('.').replaceFirstChar { it.uppercase() })
    }

    companion object {
        private const val SETTINGS_PACKAGE_NAME = "com.android.settings"
        private const val DOOMSCROLL_THRESHOLD_MS = 45L * 60L * 1_000L
        private const val MINDFUL_PASS_REMINDER_DELAY_MS = 240_000L
        private const val CHECK_INTERVAL_MS = 60L * 1_000L
    }
}

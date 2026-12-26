package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import com.example.data.local.AnchorPrefsRepository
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
        prefsRepository = AnchorPrefsRepository(applicationContext)
        overlayManager = OverlayManager(applicationContext)
        DoomscrollNotifier.ensureChannel(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkgName = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return

        // Ignore events from Anchor itself, SystemUI, the default home launcher, keyboards, or Settings
        // without tearing down an active overlay, preventing window-event flicker loops.
        if (shouldIgnorePackage(pkgName)) {
            return
        }

        // Check SharedPreferences BEFORE evaluating restricted apps:
        // if a break timer is active OR the foreground package has an unexpired 5m Mindful Pass,
        // remove any active overlay and immediately return.
        prefsRepository.reloadFromPrefs()
        val appLabel = resolveAppLabel(pkgName)
        if (prefsRepository.isBreakTimerActiveNow() ||
            prefsRepository.hasActivePassForPackage(pkgName, appLabel)
        ) {
            overlayManager.dismiss()
            resetDoomscrollTracking()
            return
        }

        // Avoid re-evaluating when an overlay is already visible for this package.
        if (overlayManager.isShowing && overlayManager.activePackageName == pkgName) {
            return
        }

        // Track continuous foreground time for 45-minute Doomscroll Pattern Interrupter
        val isTrackedSocial = prefsRepository.isTrackedSocialPackage(pkgName, appLabel)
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

        val state = prefsRepository.state.value
        val gateway = prefsRepository.findGatewayForApp(pkgName, appLabel)
        val activeRhythm = prefsRepository.findActiveRhythmForApp(appLabel, pkgName)
        val isUlyssesTimerActive = prefsRepository.isUlyssesPactTimerActiveNow()
        val isRestrictedByTimer = isUlyssesTimerActive && (gateway != null || activeRhythm != null || isTrackedSocial)

        // Rule A — Active Ulysses Pact or Active Attention Rhythm
        if (isRestrictedByTimer || activeRhythm != null) {
            val isIronclad = state.isProUnlocked && state.ulyssesPactEnabled && state.ironcladModeEnabled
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
                isProIroncladActive = isIronclad,
                initialTrigger = state.activeTriggerTag,
                isDarkTheme = prefsRepository.isDarkThemeSnapshot(),
                onReturnToFocusHome = { performHomeAction() },
                onEmergencyBreakConfirmed = { prefsRepository.emergencyBreakFromService() },
                onStepBackWithXp = { triggerTag, gatewayId ->
                    prefsRepository.recordResistedImpulse(triggerTag, gatewayId, xpAwarded = 15)
                    performHomeAction()
                },
                onGrantFiveMinPass = { triggerTag, gatewayId ->
                    prefsRepository.recordMindfulPass(
                        triggerTag = triggerTag,
                        gatewayId = gatewayId,
                        minutesDeducted = 5,
                        packageName = pkgName,
                    )
                },
                onDismissRequested = { performHomeAction() },
            )
            return
        }

        if (gateway == null) {
            overlayManager.dismiss()
            return
        }

        // Rule C — Impulse Gateway App (Daily Limit Reached)
        if (gateway.isLimitReached) {
            overlayManager.show(
                targetPackageName = pkgName,
                overlay = ActiveInterceptionOverlay.LimitReachedCoolOff(gateway = gateway),
                initialRemainingSeconds = 0,
                remainingSecondsProvider = { 0 },
                focusIntegrityStreak = state.focusIntegrityStreak,
                isProIroncladActive = false,
                initialTrigger = state.activeTriggerTag,
                isDarkTheme = prefsRepository.isDarkThemeSnapshot(),
                onReturnToFocusHome = { performHomeAction() },
                onEmergencyBreakConfirmed = {},
                onStepBackWithXp = { triggerTag, gatewayId ->
                    prefsRepository.recordResistedImpulse(triggerTag, gatewayId, xpAwarded = 15)
                    performHomeAction()
                },
                onGrantFiveMinPass = { triggerTag, gatewayId ->
                    prefsRepository.recordMindfulPass(
                        triggerTag = triggerTag,
                        gatewayId = gatewayId,
                        minutesDeducted = 5,
                        packageName = pkgName,
                    )
                },
                onDismissRequested = { performHomeAction() },
            )
            return
        }

        // Rule B — Impulse Gateway App (Under Daily Limit)
        overlayManager.show(
            targetPackageName = pkgName,
            overlay = ActiveInterceptionOverlay.BreathPacer(gateway = gateway),
            initialRemainingSeconds = 0,
            remainingSecondsProvider = { 0 },
            focusIntegrityStreak = state.focusIntegrityStreak,
            isProIroncladActive = false,
            initialTrigger = state.activeTriggerTag,
            isDarkTheme = prefsRepository.isDarkThemeSnapshot(),
            onReturnToFocusHome = { performHomeAction() },
            onEmergencyBreakConfirmed = {},
            onStepBackWithXp = { triggerTag, gatewayId ->
                prefsRepository.recordResistedImpulse(triggerTag, gatewayId, xpAwarded = 15)
                performHomeAction()
            },
            onGrantFiveMinPass = { triggerTag, gatewayId ->
                prefsRepository.recordMindfulPass(
                    triggerTag = triggerTag,
                    gatewayId = gatewayId,
                    minutesDeducted = 5,
                    packageName = pkgName,
                )
            },
            onDismissRequested = { performHomeAction() },
        )
    }

    private fun performHomeAction() {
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
        if (::overlayManager.isInitialized) {
            overlayManager.dismiss()
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        resetDoomscrollTracking()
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
        if (pkgName == "com.android.settings") return true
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
        private const val DOOMSCROLL_THRESHOLD_MS = 45L * 60L * 1_000L
        private const val CHECK_INTERVAL_MS = 60L * 1_000L
    }
}

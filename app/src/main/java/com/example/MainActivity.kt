package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.FocusSoundscapeEngine
import com.example.data.local.ThemeMode
import com.example.data.local.UlyssesFrictionLevel
import com.example.di.AnchorAppContainer
import com.example.notifications.AnchorAlarmReceiver
import com.example.notifications.AnchorAutomationScheduler
import com.example.notifications.DoomscrollNotifier
import com.example.service.AnchorFocusService
import com.example.service.AnchorQuickTileService
import com.example.service.BlockerPermissionHelper
import com.example.ui.AnchorViewModel
import com.example.ui.components.AnchorEmblem
import com.example.ui.navigation.AnchorMainScaffold
import com.example.ui.onboarding.OnboardingFlow
import com.example.ui.overlays.InterceptionOverlayHost
import com.example.ui.overlays.navigateToAndroidHome
import com.example.ui.theme.AnchorAppTheme
import com.example.widget.AnchorWidgetProvider

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AnchorAppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        DoomscrollNotifier.ensureChannels(applicationContext)
        appContainer = AnchorAppContainer.get(applicationContext)
        AnchorAutomationScheduler.syncSchedules(applicationContext)
        AnchorWidgetProvider.refreshAllWidgets(applicationContext)

        setContent {
            val viewModel: AnchorViewModel = viewModel(
                factory = remember {
                    AnchorViewModel.Factory(
                        repository = appContainer.repository,
                        prefsRepository = appContainer.prefsRepository,
                        onStartUlyssesService = {
                            AnchorFocusService.startForUlyssesSession(applicationContext)
                        },
                        onStartRhythmService = { title ->
                            AnchorFocusService.startForRhythm(applicationContext, title)
                        },
                        onStopFocusService = {
                            AnchorFocusService.stop(applicationContext)
                        },
                        onSessionCompletedNotification = { durationMinutes, wasUlyssesPact, xpAwarded ->
                            DoomscrollNotifier.sendSessionCompleteAlert(
                                context = applicationContext,
                                durationMinutes = durationMinutes,
                                xpAwarded = xpAwarded,
                                wasUlyssesPact = wasUlyssesPact,
                            )
                        },
                        onSystemSurfacesSync = {
                            AnchorWidgetProvider.refreshAllWidgets(applicationContext)
                            AnchorQuickTileService.requestTileSync(applicationContext)
                        },
                        onAutomationSchedulesChanged = {
                            AnchorAutomationScheduler.syncSchedules(applicationContext)
                        },
                    )
                },
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (uiState.preferences.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(isDarkTheme) {
                viewModel.syncDarkThemeSnapshot(isDarkTheme)
            }

            AnchorAppTheme(darkTheme = isDarkTheme) {
                Crossfade(
                    targetState = when {
                        !uiState.isInitialized -> RootDestination.LOADING
                        !uiState.preferences.onboardingCompleted -> RootDestination.ONBOARDING
                        else -> RootDestination.MAIN
                    },
                    animationSpec = tween(260),
                    label = "root_destination_crossfade",
                ) { destination ->
                    when (destination) {
                        RootDestination.LOADING -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background),
                                contentAlignment = Alignment.Center,
                            ) {
                                AnchorEmblem(size = 64.dp)
                            }
                        }

                        RootDestination.ONBOARDING -> {
                            OnboardingFlow(
                                initialBudgetMinutes = uiState.preferences.dailyAttentionBudgetMinutes,
                                initialTrigger = uiState.preferences.primaryTrigger,
                                onAccessibilityDisclosureAccepted = viewModel::recordAccessibilityDisclosureAccepted,
                                onComplete = viewModel::completeOnboarding,
                            )
                        }

                        RootDestination.MAIN -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AnchorMainScaffold(
                                    uiState = uiState,
                                    remainingSecondsFlow = viewModel.remainingSeconds,
                                    isDarkTheme = isDarkTheme,
                                    onToggleTheme = { viewModel.toggleThemeMode(isDarkTheme) },
                                    onSelectPreset = viewModel::selectTimerPreset,
                                    onSetSessionIntention = viewModel::setSessionIntention,
                                    onToggleUlyssesPact = viewModel::setUlyssesPactEnabled,
                                    onSelectUlyssesFrictionLevel = viewModel::setUlyssesFrictionLevel,
                                    onStartOrResumeTimer = viewModel::startOrResumeTimer,
                                    onStartRoomFocusSession = viewModel::startFocusSessionForDuration,
                                    onPauseTimer = viewModel::pauseTimer,
                                    onSkipRestTimer = viewModel::skipRestTimer,
                                    onEmergencyBreak = viewModel::emergencyBreakTimer,
                                    onSetSoundscapeVolume = viewModel::setSoundscapeVolume,
                                    onToggleAutoStartRest = viewModel::setAutoStartScreenFreeRest,
                                    onToggleSundayDigest = viewModel::setSundayDigestEnabled,
                                    onPreviewSundayDigest = {
                                        val sent = AnchorAlarmReceiver.sendDigestNow(
                                            context = applicationContext,
                                            repo = appContainer.prefsRepository,
                                        )
                                        if (sent) {
                                            viewModel.showBanner("Sent sample Weekly Sunday Reflection Digest")
                                        } else {
                                            viewModel.showBanner("Enable Focus Alerts & Reminders to preview the Sunday Digest")
                                            BlockerPermissionHelper.openNotificationSettings(this@MainActivity)
                                        }
                                    },
                                    onResistImpulse = viewModel::resistImpulse,
                                    onAddGatewaysBatch = viewModel::addImpulseGatewaysBatch,
                                    onUpdateGatewaySettings = viewModel::updateGatewaySettings,
                                    onRemoveGateway = viewModel::removeImpulseGateway,
                                    onSetProUnlocked = {},
                                    onRestoreStreakShield = viewModel::restoreStreakShield,
                                    onToggleRhythm = viewModel::toggleRhythmEnabled,
                                    onUpdateRhythmDays = viewModel::updateRhythmDays,
                                    onSnoozeRhythm30m = viewModel::snoozeRhythm30m,
                                    onResumeRhythmSnooze = viewModel::resumeRhythmSnooze,
                                    onTogglePreRhythmWarning = viewModel::setPreRhythmWarningEnabled,
                                    onSaveRhythm = viewModel::saveRhythm,
                                    onDeleteRhythm = viewModel::deleteRhythm,
                                    onAddBlueprint = viewModel::addBlueprint,
                                    onDismissSessionComplete = viewModel::dismissSessionComplete,
                                    onOpenOverlay = viewModel::showOverlay,
                                    onShowBanner = viewModel::showBanner,
                                    onResumeSync = viewModel::syncFromSystemState,
                                    onSaveDisplayName = viewModel::updateDisplayName,
                                    onExportBackupJson = viewModel::exportBackupJson,
                                    onImportBackupJson = viewModel::importBackupJson,
                                    onPartnerInviteSent = viewModel::recordPartnerInviteSent,
                                    onPairPartnerCode = viewModel::pairAccountabilityPartner,
                                    onUnpairPartner = viewModel::unpairAccountabilityPartner,
                                    onAwardRoomCompletionXp = viewModel::awardRoomCompletionXp,
                                    onAccessibilityDisclosureAccepted = viewModel::recordAccessibilityDisclosureAccepted,
                                    soundscapeEngine = appContainer.soundscapeEngine,
                                    onDismissBanner = viewModel::dismissBanner,
                                )

                                activeOverlay?.let { overlay ->
                                    val liveRemainingSeconds by viewModel.remainingSeconds.collectAsStateWithLifecycle()
                                    InterceptionOverlayHost(
                                        overlay = overlay,
                                        remainingTimerSeconds = liveRemainingSeconds,
                                        focusIntegrityStreak = uiState.interactive.focusIntegrityStreak,
                                        ulyssesFrictionLevel = if (uiState.interactive.ulyssesPactEnabled) {
                                            uiState.interactive.ulyssesFrictionLevel
                                        } else {
                                            UlyssesFrictionLevel.MINDFUL
                                        },
                                        initialTrigger = uiState.effectiveTriggerTag,
                                        onReturnToFocusHome = {
                                            viewModel.dismissOverlay()
                                            navigateToAndroidHome(this@MainActivity)
                                        },
                                        onEmergencyBreakConfirmed = {
                                            viewModel.emergencyBreakTimer()
                                            viewModel.dismissOverlay()
                                        },
                                        onStepBackWithXp = { triggerTag, gatewayId ->
                                            viewModel.resistImpulse(triggerTag, gatewayId)
                                            viewModel.dismissOverlay()
                                            navigateToAndroidHome(this@MainActivity)
                                        },
                                        onGrantFiveMinPass = { triggerTag, gatewayId, intention ->
                                            viewModel.enterMindfullyFiveMinPass(triggerTag, gatewayId, intention)
                                            viewModel.dismissOverlay()
                                        },
                                        onDismiss = viewModel::dismissOverlay,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Restores or revokes Pro on launch and whenever the user returns.
        appContainer.billingManager.startConnection()
    }

    override fun onDestroy() {
        FocusSoundscapeEngine.stopImmediate()
        if (::appContainer.isInitialized) {
            appContainer.soundscapeEngine.stop()
        }
        super.onDestroy()
    }
}

private enum class RootDestination {
    LOADING,
    ONBOARDING,
    MAIN,
}

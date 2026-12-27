package com.example.ui.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsPaused
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.FocusSoundscapeEngine
import com.example.audio.FocusSoundscapeOption
import com.example.audio.SoundscapeEngine
import com.example.data.apps.InstalledAppsHelper
import com.example.data.local.AnchorInteractiveState
import com.example.data.local.CalmDigestSummary
import com.example.data.local.FocusSessionRecord
import com.example.data.local.ImpulseGatewayItem
import com.example.data.local.UlyssesFrictionLevel
import com.example.monetization.findActivity
import com.example.notifications.DoomscrollNotifier
import com.example.service.BatteryOptimizationHelper
import com.example.service.BlockerPermissionHelper
import com.example.ui.AnchorTimerState
import com.example.ui.AnchorUiState
import com.example.ui.components.AnchorCard
import com.example.ui.components.AnchorEmblem
import com.example.ui.components.EditorialBadge
import com.example.ui.insights.NeuralSoundscapePlayerCard
import com.example.ui.model.formatBudgetDuration
import com.example.ui.model.formatTimerMmSs
import com.example.ui.overlays.AccessibilityDisclosureModal
import com.example.ui.overlays.ActiveInterceptionOverlay
import com.example.ui.settings.ProfileSettingsSheetContent
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularMetricStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnchorHomeScreen(
    uiState: AnchorUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectPreset: (minutes: Int, isCustom: Boolean) -> Unit,
    onToggleUlyssesPact: (Boolean) -> Unit,
    onSelectUlyssesFrictionLevel: (UlyssesFrictionLevel) -> Unit,
    onStartOrResumeTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onEmergencyBreak: () -> Unit,
    onResistImpulse: (triggerTag: String, gatewayId: String?) -> Unit,
    onEnterMindfully: (triggerTag: String, gatewayId: String?, intention: String) -> Unit,
    onAddGateway: (name: String, limit: Int, packageName: String) -> Unit,
    onRemoveGateway: (id: String) -> Unit,
    onSetProUnlocked: (Boolean) -> Unit,
    onRestoreStreakShield: (Boolean) -> Unit,
    onDismissSessionComplete: () -> Unit,
    onOpenOverlay: (ActiveInterceptionOverlay) -> Unit,
    onShowBanner: (String) -> Unit,
    onResumeSync: () -> Unit,
    isAuthBusy: Boolean,
    onSaveDisplayName: (String) -> Unit,
    onContinueWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onAccessibilityDisclosureAccepted: () -> Unit,
    soundscapeEngine: SoundscapeEngine,
    modifier: Modifier = Modifier,
) {
    var breathSheetGateway by remember { mutableStateOf<ImpulseGatewayItem?>(null) }
    var showBreathSheet by remember { mutableStateOf(false) }
    var showEmergencyBreakDialog by remember { mutableStateOf(false) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }
    var showAddGatewayDialog by remember { mutableStateOf(false) }
    var showPaywallSheet by remember { mutableStateOf(false) }
    var showStreakShieldDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    var showFocusReceiptDialog by remember { mutableStateOf(false) }
    var receiptSessionMinutes by remember { mutableStateOf<Int?>(null) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isAccessibilityEnabled by remember {
        mutableStateOf(BlockerPermissionHelper.isAccessibilityServiceEnabled(context))
    }
    var isOverlayGranted by remember {
        mutableStateOf(BlockerPermissionHelper.isOverlayPermissionGranted(context))
    }
    var hasNotificationPermission by remember {
        mutableStateOf(DoomscrollNotifier.hasNotificationPermission(context))
    }
    var isNotificationListenerEnabled by remember {
        mutableStateOf(BlockerPermissionHelper.isNotificationListenerEnabled(context))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = BlockerPermissionHelper.isAccessibilityServiceEnabled(context)
                isOverlayGranted = BlockerPermissionHelper.isOverlayPermissionGranted(context)
                hasNotificationPermission = DoomscrollNotifier.hasNotificationPermission(context)
                isNotificationListenerEnabled = BlockerPermissionHelper.isNotificationListenerEnabled(context)
                isBatteryUnrestricted = BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context)
                onResumeSync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted || DoomscrollNotifier.hasNotificationPermission(context)
        if (hasNotificationPermission) {
            onShowBanner("Focus alerts & reminders enabled")
        } else if (BlockerPermissionHelper.shouldOpenNotificationSettingsInsteadOfPrompt(context.findActivity())) {
            onShowBanner("Notifications blocked — tap Allow or Enable Alerts to open Notification Settings")
        } else {
            onShowBanner("Notifications declined — enable alerts to receive pass warnings & check-ins")
        }
    }

    val requestNotificationPermissionOrSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val activity = context.findActivity()
            if (BlockerPermissionHelper.shouldOpenNotificationSettingsInsteadOfPrompt(activity)) {
                BlockerPermissionHelper.openNotificationSettings(context)
            } else {
                BlockerPermissionHelper.markNotificationPromptShown(context)
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else if (!DoomscrollNotifier.hasNotificationPermission(context)) {
            BlockerPermissionHelper.openNotificationSettings(context)
        } else {
            hasNotificationPermission = true
            onShowBanner("Focus alerts & reminders are ready")
        }
    }

    val interactive = uiState.interactive
    val activeFocusSoundscape by FocusSoundscapeEngine.activeSoundscape.collectAsStateWithLifecycle()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                AnchorTopHeader(
                    isDarkTheme = isDarkTheme,
                    isProUnlocked = interactive.isProUnlocked,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = { showSettingsSheet = true },
                    onShareReceipt = {
                        receiptSessionMinutes = null
                        showFocusReceiptDialog = true
                    },
                )
            }

            if (!isAccessibilityEnabled || !isOverlayGranted) {
                item {
                    BlockerPermissionsBanner(
                        accessibilityEnabled = isAccessibilityEnabled,
                        overlayGranted = isOverlayGranted,
                        onOpenAccessibility = {
                            if (!isAccessibilityEnabled) {
                                showAccessibilityDisclosure = true
                            } else {
                                BlockerPermissionHelper.openAccessibilitySettings(context)
                            }
                        },
                        onOpenOverlay = { BlockerPermissionHelper.openOverlaySettings(context) },
                    )
                }
            }

            item {
                FocusTimerHeroCard(
                    timerState = uiState.timerState,
                    selectedPresetMinutes = interactive.selectedPresetMinutes,
                    customDurationMinutes = interactive.customDurationMinutes,
                    isCustomSelected = interactive.isCustomPresetSelected,
                    ulyssesPactEnabled = interactive.ulyssesPactEnabled,
                    ulyssesFrictionLevel = interactive.ulyssesFrictionLevel,
                    isProUnlocked = interactive.isProUnlocked,
                    activeSoundscape = activeFocusSoundscape,
                    onSelectSoundscape = { option ->
                        if (option.isPro && !interactive.isProUnlocked) {
                            showPaywallSheet = true
                        } else if (option == FocusSoundscapeOption.OFF) {
                            FocusSoundscapeEngine.stop()
                        } else {
                            soundscapeEngine.stop()
                            FocusSoundscapeEngine.play(option)
                        }
                    },
                    onSelectPreset = onSelectPreset,
                    onOpenCustomDuration = { showCustomDurationDialog = true },
                    onToggleUlyssesPact = onToggleUlyssesPact,
                    onSelectUlyssesFrictionLevel = onSelectUlyssesFrictionLevel,
                    onStartOrResume = onStartOrResumeTimer,
                    onPause = onPauseTimer,
                    onOpenEmergencyBreak = { showEmergencyBreakDialog = true },
                    onOpenBreathPacer = {
                        breathSheetGateway = null
                        showBreathSheet = true
                    },
                )
            }

            item {
                ProgressMetricsRow(
                    streakDays = interactive.focusIntegrityStreak,
                    clarityXp = interactive.clarityXp,
                    shieldsRemaining = interactive.weeklyShieldsRemaining,
                    shieldsTotal = interactive.weeklyShieldsTotal,
                    onClickShields = { showStreakShieldDialog = true },
                )
            }

            item {
                DailyBudgetCard(
                    budgetMinutes = uiState.preferences.dailyAttentionBudgetMinutes,
                    usedMinutes = interactive.budgetUsedMinutes,
                    remainingMinutes = uiState.remainingBudgetMinutes,
                    progress = uiState.budgetProgress,
                    activeTriggerTag = uiState.effectiveTriggerTag,
                    resistedImpulses = interactive.resistedImpulses,
                )
            }

            item {
                ImpulseGatewaysCard(
                    gateways = interactive.gateways,
                    isProUnlocked = interactive.isProUnlocked,
                    onTestPause = { gateway ->
                        when {
                            gateway.hasActiveCooldown() -> onOpenOverlay(
                                ActiveInterceptionOverlay.BreathPacer(gateway, gateway.cooldownUntilMs),
                            )
                            gateway.isLimitReached && !gateway.hasActivePass() -> onOpenOverlay(
                                ActiveInterceptionOverlay.LimitReachedCoolOff(gateway),
                            )
                            else -> onOpenOverlay(ActiveInterceptionOverlay.BreathPacer(gateway))
                        }
                    },
                    onRemoveGateway = onRemoveGateway,
                    onAddClick = {
                        if (!interactive.isProUnlocked &&
                            interactive.gateways.size >= AnchorInteractiveState.FREE_GATEWAY_LIMIT
                        ) {
                            showPaywallSheet = true
                        } else {
                            showAddGatewayDialog = true
                        }
                    },
                )
            }

            item {
                val sampleGateway = interactive.gateways.firstOrNull()
                    ?: ImpulseGatewayItem(
                        id = "preview_youtube",
                        appName = "YouTube",
                        opensUsed = 1,
                        opensLimit = 3,
                        category = "Video",
                        packageName = "com.google.android.youtube",
                    )
                val limitReachedGateway = interactive.gateways.firstOrNull { it.isLimitReached }
                    ?: sampleGateway.copy(opensUsed = sampleGateway.opensLimit)

                FocusGuardCard(
                    hasNotificationPermission = hasNotificationPermission,
                    onEnableNotifications = requestNotificationPermissionOrSettings,
                    onSendTestCheckIn = {
                        val sent = DoomscrollNotifier.sendGentleCheckIn(
                            context = context,
                            appName = sampleGateway.appName,
                            continuousMinutes = 45,
                        )
                        if (sent) {
                            onShowBanner("Sent 45m mindful check-in notification")
                        } else {
                            requestNotificationPermissionOrSettings()
                        }
                    },
                    onPreviewUlysses = {
                        onOpenOverlay(ActiveInterceptionOverlay.UlyssesFocus(sampleGateway.appName))
                    },
                    onPreviewBreathPacer = {
                        onOpenOverlay(ActiveInterceptionOverlay.BreathPacer(sampleGateway))
                    },
                    onPreviewLimitReached = {
                        onOpenOverlay(ActiveInterceptionOverlay.LimitReachedCoolOff(limitReachedGateway))
                    },
                )
            }

            item {
                RecentSessionsCard(sessions = interactive.recentSessions.take(4))
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    // 6-Second Breath Pacer Sheet (Log an Impulse + Test Pause)
    if (showBreathSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBreathSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            BreathPacerSheetContent(
                gatewayContext = breathSheetGateway,
                initialTrigger = uiState.effectiveTriggerTag,
                onStepBack = { triggerTag ->
                    onResistImpulse(triggerTag, breathSheetGateway?.id)
                    showBreathSheet = false
                },
                onEnterMindfully = { triggerTag, gatewayId, intention ->
                    onEnterMindfully(triggerTag, gatewayId, intention)
                    showBreathSheet = false
                },
            )
        }
    }

    // Anchor Pro Paywall Preview Sheet
    if (showPaywallSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPaywallSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            AnchorProPaywallSheetContent(
                isProUnlocked = interactive.isProUnlocked,
                onClose = { showPaywallSheet = false },
            )
        }
    }

    if (showEmergencyBreakDialog) {
        EmergencyBreakDialog(
            onDismiss = { showEmergencyBreakDialog = false },
            onConfirmBreak = {
                showEmergencyBreakDialog = false
                onEmergencyBreak()
            },
            frictionLevel = if (interactive.ulyssesPactEnabled) {
                interactive.ulyssesFrictionLevel
            } else {
                UlyssesFrictionLevel.MINDFUL
            },
            isProUnlocked = interactive.isProUnlocked,
            onOpenPaywall = { showPaywallSheet = true },
        )
    }

    if (showCustomDurationDialog) {
        CustomDurationDialog(
            initialMinutes = interactive.customDurationMinutes,
            onDismiss = { showCustomDurationDialog = false },
            onSave = { mins ->
                showCustomDurationDialog = false
                onSelectPreset(mins, true)
            },
        )
    }

    if (showAddGatewayDialog) {
        AddGatewayDialog(
            onDismiss = { showAddGatewayDialog = false },
            onAdd = { name, limit, packageName ->
                showAddGatewayDialog = false
                onAddGateway(name, limit, packageName)
            },
        )
    }

    if (showStreakShieldDialog) {
        StreakShieldDialog(
            shieldsRemaining = interactive.weeklyShieldsRemaining,
            shieldsTotal = interactive.weeklyShieldsTotal,
            streakDays = interactive.focusIntegrityStreak,
            isProUnlocked = interactive.isProUnlocked,
            canRestoreWithAd = interactive.canRestoreShieldWithAd,
            onDismiss = { showStreakShieldDialog = false },
            onRestoreWithShield = { viaAd ->
                showStreakShieldDialog = false
                onRestoreStreakShield(viaAd)
            },
            onOpenPaywall = { showPaywallSheet = true },
        )
    }

    val completedMinutes = uiState.sessionCompletedDurationMinutes
    if (completedMinutes != null) {
        AlertDialog(
            onDismissRequest = onDismissSessionComplete,
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    EditorialBadge(
                        text = "+25 CLARITY XP",
                        dotColor = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${completedMinutes}m Anchor Complete",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = "Rest your prefrontal cortex with a soothing ambient reset before returning to your day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                        textAlign = TextAlign.Center,
                    )
                    uiState.sessionCompletedCalmDigest?.let { calmDigest ->
                        CalmDigestSummaryCard(digest = calmDigest)
                    }
                    NeuralSoundscapePlayerCard(
                        isProUnlocked = interactive.isProUnlocked,
                        soundscapeEngine = soundscapeEngine,
                        onRequestPaywall = {
                            onDismissSessionComplete()
                            showPaywallSheet = true
                        },
                    )
                    OutlinedButton(
                        onClick = {
                            receiptSessionMinutes = completedMinutes
                            onDismissSessionComplete()
                            showFocusReceiptDialog = true
                        },
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("session_complete_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Share Focus Receipt",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissSessionComplete) {
                    Text("Done", color = MaterialTheme.colorScheme.primary)
                }
            },
        )
    }

    if (showFocusReceiptDialog) {
        FocusReceiptShareDialog(
            data = FocusReceiptData(
                consistencyTier = interactive.consistencyTier.title,
                streakDays = interactive.focusIntegrityStreak,
                clarityXp = interactive.clarityXp,
                minutesReclaimed = interactive.estimatedTimeSavedMinutes,
                displayName = interactive.displayName,
                completedSessionMinutes = receiptSessionMinutes,
            ),
            onDismiss = {
                showFocusReceiptDialog = false
                receiptSessionMinutes = null
            },
            onShareError = { message ->
                onShowBanner(message)
            },
        )
    }

    // Profile & Settings Sheet (includes "Keep Anchor Reliable" battery diagnostic card)
    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            ProfileSettingsSheetContent(
                interactive = interactive,
                isAuthBusy = isAuthBusy,
                isDarkTheme = isDarkTheme,
                isAccessibilityEnabled = isAccessibilityEnabled,
                isOverlayGranted = isOverlayGranted,
                hasNotificationPermission = hasNotificationPermission,
                isNotificationListenerEnabled = isNotificationListenerEnabled,
                isBatteryUnrestricted = isBatteryUnrestricted,
                detectedManufacturer = remember { BatteryOptimizationHelper.detectManufacturerGroup() },
                onSaveDisplayName = onSaveDisplayName,
                onContinueWithGoogle = onContinueWithGoogle,
                onSignOut = onSignOut,
                onToggleTheme = onToggleTheme,
                onRequestAccessibility = {
                    showSettingsSheet = false
                    if (!isAccessibilityEnabled) {
                        showAccessibilityDisclosure = true
                    } else {
                        BlockerPermissionHelper.openAccessibilitySettings(context)
                    }
                },
                onOpenOverlaySettings = { BlockerPermissionHelper.openOverlaySettings(context) },
                onRequestNotifications = requestNotificationPermissionOrSettings,
                onOpenNotificationListenerSettings = {
                    BlockerPermissionHelper.openNotificationListenerSettings(context)
                },
                onRequestUnrestrictedBattery = {
                    BatteryOptimizationHelper.openIgnoreBatteryOptimizations(context)
                },
                onToggleSimulatePro = onSetProUnlocked,
            )
        }
    }

    // Standalone Play-Compliant Accessibility Prominent Disclosure Modal
    if (showAccessibilityDisclosure) {
        AccessibilityDisclosureModal(
            onAgreeAndOpenSettings = {
                onAccessibilityDisclosureAccepted()
                showAccessibilityDisclosure = false
                BlockerPermissionHelper.openAccessibilitySettings(context)
            },
            onDecline = {
                showAccessibilityDisclosure = false
            },
        )
    }
}

@Composable
private fun AnchorTopHeader(
    isDarkTheme: Boolean,
    isProUnlocked: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onShareReceipt: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenSettings)
                .padding(end = 8.dp, top = 2.dp, bottom = 2.dp)
                .testTag("profile_emblem_button"),
        ) {
            AnchorEmblem(size = 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.anchor_eyebrow),
                    style = MaterialTheme.typography.labelSmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (isProUnlocked) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = AnchorTheme.extendedColors.alertContainer,
                        ) {
                            Text(
                                text = "PRO",
                                style = MaterialTheme.typography.labelSmall,
                                color = AnchorTheme.extendedColors.onAlertContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = AnchorTheme.extendedColors.cardBackground,
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Open settings and reliability",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = AnchorTheme.extendedColors.cardBackground,
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
            ) {
                IconButton(
                    onClick = onShareReceipt,
                    modifier = Modifier.testTag("home_share_receipt_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share Anchor Focus Receipt",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = AnchorTheme.extendedColors.cardBackground,
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
            ) {
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("theme_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = stringResource(R.string.anchor_theme_toggle_cd),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusTimerHeroCard(
    timerState: AnchorTimerState,
    selectedPresetMinutes: Int,
    customDurationMinutes: Int,
    isCustomSelected: Boolean,
    ulyssesPactEnabled: Boolean,
    ulyssesFrictionLevel: UlyssesFrictionLevel,
    isProUnlocked: Boolean,
    activeSoundscape: FocusSoundscapeOption,
    onSelectSoundscape: (FocusSoundscapeOption) -> Unit,
    onSelectPreset: (minutes: Int, isCustom: Boolean) -> Unit,
    onOpenCustomDuration: () -> Unit,
    onToggleUlyssesPact: (Boolean) -> Unit,
    onSelectUlyssesFrictionLevel: (UlyssesFrictionLevel) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onOpenEmergencyBreak: () -> Unit,
    onOpenBreathPacer: () -> Unit,
) {
    val rawProgress = if (timerState.totalSeconds > 0) {
        (timerState.totalSeconds - timerState.remainingSeconds).toFloat() / timerState.totalSeconds.toFloat()
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(400),
        label = "focus_ring_progress",
    )

    val trackColor = AnchorTheme.extendedColors.hairlineBorder
    val progressColor = MaterialTheme.colorScheme.primary
    val accentDot = AnchorTheme.extendedColors.alertAccent

    val hideEarlyExit = ulyssesPactEnabled && ulyssesFrictionLevel == UlyssesFrictionLevel.IRONCLAD

    AnchorCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EditorialBadge(
                text = when {
                    timerState.isRunning && ulyssesPactEnabled -> "ULYSSES PACT LOCKED"
                    timerState.isRunning -> "SESSION IN PROGRESS"
                    timerState.isPaused -> "SESSION PAUSED"
                    else -> "PREFRONTAL FOCUS"
                },
                dotColor = if (timerState.isRunning && ulyssesPactEnabled) accentDot else progressColor,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier.size(152.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 7.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                    if (animatedProgress > 0.001f) {
                        drawArc(
                            color = if (ulyssesPactEnabled && timerState.isRunning) accentDot else progressColor,
                            startAngle = -90f,
                            sweepAngle = animatedProgress * 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    } else {
                        drawCircle(
                            color = accentDot,
                            radius = 4.dp.toPx(),
                            center = Offset(size.width / 2f, inset),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatTimerMmSs(timerState.remainingSeconds),
                        style = TabularDisplayStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("focus_timer_readout"),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            timerState.isRunning && ulyssesPactEnabled -> "Boundary held"
                            timerState.isRunning -> "Stay anchored"
                            timerState.isPaused -> "Paused"
                            else -> "Deep Focus"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Duration preset chips (25m, 45m, 90m, Custom)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (timerState.isActive) 0.55f else 1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PresetChip(
                    label = "25m",
                    selected = !isCustomSelected && selectedPresetMinutes == 25,
                    enabled = !timerState.isActive,
                    onClick = { onSelectPreset(25, false) },
                    modifier = Modifier.weight(1f).testTag("preset_25m"),
                )
                PresetChip(
                    label = "45m",
                    selected = !isCustomSelected && selectedPresetMinutes == 45,
                    enabled = !timerState.isActive,
                    onClick = { onSelectPreset(45, false) },
                    modifier = Modifier.weight(1f).testTag("preset_45m"),
                )
                PresetChip(
                    label = "90m",
                    selected = !isCustomSelected && selectedPresetMinutes == 90,
                    enabled = !timerState.isActive,
                    onClick = { onSelectPreset(90, false) },
                    modifier = Modifier.weight(1f).testTag("preset_90m"),
                )
                PresetChip(
                    label = if (isCustomSelected) "${customDurationMinutes}m" else "Custom",
                    selected = isCustomSelected,
                    enabled = !timerState.isActive,
                    onClick = onOpenCustomDuration,
                    modifier = Modifier.weight(1.15f).testTag("preset_custom"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Ulysses Pact toggle row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AnchorTheme.extendedColors.cardSubtle,
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (ulyssesPactEnabled) accentDot else AnchorTheme.extendedColors.mutedText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Ulysses Pact",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (ulyssesPactEnabled) {
                                        when (ulyssesFrictionLevel) {
                                            UlyssesFrictionLevel.MINDFUL -> "Mindful · 15-word reflection exit"
                                            UlyssesFrictionLevel.STRICT -> "Strict · 30s wait + 30-word note"
                                            UlyssesFrictionLevel.IRONCLAD -> "Ironclad · Zero early bypass"
                                        }
                                    } else {
                                        "Allow normal pause"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AnchorTheme.extendedColors.mutedText,
                                )
                            }
                        }
                        Switch(
                            checked = ulyssesPactEnabled,
                            onCheckedChange = onToggleUlyssesPact,
                            enabled = !timerState.isActive,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = accentDot,
                                uncheckedThumbColor = AnchorTheme.extendedColors.mutedText,
                                uncheckedTrackColor = AnchorTheme.extendedColors.cardBackground,
                            ),
                            modifier = Modifier.testTag("ulysses_pact_switch"),
                        )
                    }

                    if (ulyssesPactEnabled) {
                        HorizontalDivider(
                            color = AnchorTheme.extendedColors.hairlineBorder,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                        UlyssesFrictionSegmentedSelector(
                            selectedLevel = ulyssesFrictionLevel,
                            enabled = !timerState.isActive,
                            onSelectLevel = onSelectUlyssesFrictionLevel,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FocusSoundscapeSelectorRow(
                activeSoundscape = activeSoundscape,
                isProUnlocked = isProUnlocked,
                onSelectSoundscape = onSelectSoundscape,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons (Start Anchor vs Running Pause + Emergency Break)
            if (!timerState.isActive) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(onClick = onStartOrResume)
                        .testTag("start_anchor_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Start ${selectedPresetMinutes}m Anchor",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val pauseEnabled = !ulyssesPactEnabled
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = if (pauseEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            AnchorTheme.extendedColors.hairlineBorder.copy(alpha = 0.7f)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .clickable(enabled = pauseEnabled) {
                                if (timerState.isPaused) onStartOrResume() else onPause()
                            }
                            .testTag("pause_resume_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (timerState.isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                contentDescription = null,
                                tint = if (pauseEnabled) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    AnchorTheme.extendedColors.mutedText
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (timerState.isPaused) "Resume" else "Pause",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (pauseEnabled) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    AnchorTheme.extendedColors.mutedText
                                },
                            )
                        }
                    }

                    if (!hideEarlyExit) {
                        OutlinedButton(
                            onClick = onOpenEmergencyBreak,
                            shape = RoundedCornerShape(100.dp),
                            border = BorderStroke(1.dp, accentDot.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1.15f)
                                .height(50.dp)
                                .testTag("emergency_break_button"),
                        ) {
                            Text(
                                text = "Emergency Break",
                                style = MaterialTheme.typography.labelLarge,
                                color = accentDot,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(100.dp),
                color = AnchorTheme.extendedColors.cardSubtle,
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .clickable(onClick = onOpenBreathPacer)
                    .testTag("open_trigger_log_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Psychology,
                        contentDescription = null,
                        tint = accentDot,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.anchor_log_trigger),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusSoundscapeSelectorRow(
    activeSoundscape: FocusSoundscapeOption,
    isProUnlocked: Boolean,
    onSelectSoundscape: (FocusSoundscapeOption) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Air,
                    contentDescription = null,
                    tint = if (activeSoundscape != FocusSoundscapeOption.OFF) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        AnchorTheme.extendedColors.mutedText
                    },
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Focus Soundscape",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = if (activeSoundscape == FocusSoundscapeOption.OFF) {
                    "Off-grid audio"
                } else {
                    "Playing ${activeSoundscape.displayName}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (activeSoundscape != FocusSoundscapeOption.OFF) {
                    MaterialTheme.colorScheme.primary
                } else {
                    AnchorTheme.extendedColors.mutedText
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("home_soundscape_selector_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FocusSoundscapeOption.entries.forEach { option ->
                val selected = activeSoundscape == option
                val locked = option.isPro && !isProUnlocked
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = when {
                        selected -> MaterialTheme.colorScheme.primaryContainer
                        else -> AnchorTheme.extendedColors.cardSubtle
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = when {
                            selected -> MaterialTheme.colorScheme.primary
                            else -> AnchorTheme.extendedColors.hairlineBorder
                        },
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .clickable { onSelectSoundscape(option) }
                        .testTag("soundscape_pill_${option.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (locked) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Anchor Pro",
                                tint = AnchorTheme.extendedColors.alertAccent,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Text(
                            text = option.chipLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = when {
                                selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else AnchorTheme.extendedColors.cardSubtle,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.hairlineBorder,
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = label,
                style = TabularCaptionStyle.copy(
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UlyssesFrictionSegmentedSelector(
    selectedLevel: UlyssesFrictionLevel,
    enabled: Boolean,
    onSelectLevel: (UlyssesFrictionLevel) -> Unit,
) {
    val accentDot = AnchorTheme.extendedColors.alertAccent
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = AnchorTheme.extendedColors.cardBackground,
        border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.65f)
            .testTag("ulysses_friction_selector"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UlyssesFrictionLevel.entries.forEach { level ->
                val isSelected = selectedLevel == level
                val activeBg = if (level == UlyssesFrictionLevel.MINDFUL) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    accentDot.copy(alpha = 0.14f)
                }
                val activeBorder = if (level == UlyssesFrictionLevel.MINDFUL) {
                    MaterialTheme.colorScheme.primary
                } else {
                    accentDot
                }
                val activeText = if (level == UlyssesFrictionLevel.MINDFUL) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    accentDot
                }

                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (isSelected) activeBg else AnchorTheme.extendedColors.cardBackground,
                    border = if (isSelected) BorderStroke(1.dp, activeBorder) else null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(enabled = enabled) { onSelectLevel(level) }
                        .testTag("ulysses_friction_${level.name.lowercase()}"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    ) {
                        Text(
                            text = level.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) activeText else AnchorTheme.extendedColors.mutedText,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressMetricsRow(
    streakDays: Int,
    clarityXp: Int,
    shieldsRemaining: Int,
    shieldsTotal: Int,
    onClickShields: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MetricTile(
            label = stringResource(R.string.anchor_focus_streak),
            value = "${streakDays}d",
            icon = Icons.Outlined.Spa,
            modifier = Modifier.weight(1f),
        )
        MetricTile(
            label = stringResource(R.string.anchor_clarity_xp),
            value = clarityXp.toString(),
            icon = Icons.Outlined.Psychology,
            modifier = Modifier.weight(1f),
        )
        MetricTile(
            label = stringResource(R.string.anchor_streak_shields),
            value = "$shieldsRemaining/$shieldsTotal",
            icon = Icons.Outlined.Shield,
            onClick = onClickShields,
            highlightBorder = true,
            modifier = Modifier
                .weight(1f)
                .testTag("weekly_shields_card"),
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    highlightBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val clickableModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    AnchorCard(
        modifier = clickableModifier,
        borderColor = if (highlightBorder) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            AnchorTheme.extendedColors.hairlineBorder
        },
        contentPadding = PaddingValues(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = TabularMetricStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AnchorTheme.extendedColors.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DailyBudgetCard(
    budgetMinutes: Int,
    usedMinutes: Int,
    remainingMinutes: Int,
    progress: Float,
    activeTriggerTag: String,
    resistedImpulses: Int,
) {
    val barColor = if (progress >= 0.85f) {
        AnchorTheme.extendedColors.alertAccent
    } else {
        MaterialTheme.colorScheme.primary
    }

    AnchorCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.onboarding_budget_label),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$resistedImpulses impulses resisted",
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }
            Text(
                text = formatBudgetDuration(remainingMinutes),
                style = TabularMetricStyle,
                color = barColor,
                modifier = Modifier.testTag("budget_remaining_metric"),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(AnchorTheme.extendedColors.hairlineBorder.copy(alpha = 0.7f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(barColor),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${formatBudgetDuration(usedMinutes)} used of ${formatBudgetDuration(budgetMinutes)}",
                style = TabularCaptionStyle,
                color = AnchorTheme.extendedColors.mutedText,
            )
            if (activeTriggerTag.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = AnchorTheme.extendedColors.alertContainer,
                    modifier = Modifier.testTag("active_trigger_badge"),
                ) {
                    Text(
                        text = activeTriggerTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = AnchorTheme.extendedColors.onAlertContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ImpulseGatewaysCard(
    gateways: List<ImpulseGatewayItem>,
    isProUnlocked: Boolean,
    onTestPause: (ImpulseGatewayItem) -> Unit,
    onRemoveGateway: (String) -> Unit,
    onAddClick: () -> Unit,
) {
    val activeCount = gateways.size
    val atFreeCap = !isProUnlocked && activeCount >= AnchorInteractiveState.FREE_GATEWAY_LIMIT

    AnchorCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.anchor_gateways_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (atFreeCap) {
                    AnchorTheme.extendedColors.alertContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
            ) {
                Text(
                    text = if (isProUnlocked) {
                        "$activeCount Pro active"
                    } else {
                        "$activeCount/${AnchorInteractiveState.FREE_GATEWAY_LIMIT} free active"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (atFreeCap) {
                        AnchorTheme.extendedColors.onAlertContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        gateways.forEachIndexed { index, gateway ->
            if (index > 0) {
                Spacer(modifier = Modifier.height(10.dp))
            }
            GatewayItemCard(
                gateway = gateway,
                onTestPause = { onTestPause(gateway) },
                onRemove = { onRemoveGateway(gateway.id) },
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedButton(
            onClick = onAddClick,
            shape = RoundedCornerShape(100.dp),
            border = BorderStroke(
                1.dp,
                if (atFreeCap) {
                    AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("add_gateway_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = if (atFreeCap) AnchorTheme.extendedColors.alertAccent else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (atFreeCap) "Add Impulse Gateway (Pro)" else "Add Impulse Gateway",
                style = MaterialTheme.typography.labelLarge,
                color = if (atFreeCap) AnchorTheme.extendedColors.alertAccent else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun GatewayItemCard(
    gateway: ImpulseGatewayItem,
    onTestPause: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    val appIcon = remember(gateway.packageName, gateway.appName) {
        InstalledAppsHelper.loadAppIconBitmap(
            context = context,
            packageName = gateway.packageName,
            appName = gateway.appName,
        )
    }
    val ratio = if (gateway.opensLimit > 0) {
        gateway.opensUsed.toFloat() / gateway.opensLimit.toFloat()
    } else {
        0f
    }
    val pipActiveColor = when {
        ratio >= 0.8f -> AnchorTheme.extendedColors.alertAccent
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AnchorTheme.extendedColors.cardSubtle,
        border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (appIcon != null) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = "${gateway.appName} icon",
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(
                                BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                                RoundedCornerShape(10.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = gateway.appName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                ) {
                    Text(
                        text = gateway.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (gateway.isLimitReached) {
                                "${gateway.opensUsed}/${gateway.opensLimit} opens · cap"
                            } else {
                                "${gateway.opensUsed}/${gateway.opensLimit} opens today"
                            },
                            style = TabularCaptionStyle,
                            color = if (ratio >= 0.8f) {
                                AnchorTheme.extendedColors.alertAccent
                            } else {
                                AnchorTheme.extendedColors.mutedText
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (gateway.hasActivePass()) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "5m pass",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        } else if (gateway.hasActiveCooldown()) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = AnchorTheme.extendedColors.alertContainer,
                            ) {
                                Text(
                                    text = "Cool-down",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AnchorTheme.extendedColors.onAlertContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .clickable(onClick = onTestPause)
                            .testTag("test_pause_${gateway.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Air,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Test Pause",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Remove ${gateway.appName}",
                            tint = AnchorTheme.extendedColors.mutedText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Colored progress pips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val totalPips = gateway.opensLimit.coerceIn(1, 10)
                repeat(totalPips) { idx ->
                    val filled = idx < gateway.opensUsed
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(
                                if (filled) {
                                    pipActiveColor
                                } else {
                                    AnchorTheme.extendedColors.hairlineBorder.copy(alpha = 0.75f)
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusGuardCard(
    hasNotificationPermission: Boolean,
    onEnableNotifications: () -> Unit,
    onSendTestCheckIn: () -> Unit,
    onPreviewUlysses: () -> Unit,
    onPreviewBreathPacer: () -> Unit,
    onPreviewLimitReached: () -> Unit,
) {
    AnchorCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Focus Guard & Check-Ins",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (hasNotificationPermission) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    AnchorTheme.extendedColors.alertContainer
                },
                modifier = if (hasNotificationPermission) {
                    Modifier.testTag("focus_guard_alerts_badge")
                } else {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(onClick = onEnableNotifications)
                        .testTag("focus_guard_alerts_badge")
                },
            ) {
                Text(
                    text = if (hasNotificationPermission) "Alerts Ready" else "Enable Alerts",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasNotificationPermission) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        AnchorTheme.extendedColors.onAlertContainer
                    },
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Real-time app interception runs automatically once Blocker Permissions are enabled. Preview any overlay below or test the gentle 45-minute scrolling check-in.",
            style = MaterialTheme.typography.bodySmall,
            color = AnchorTheme.extendedColors.mutedText,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GuardOverlayPreviewChip(
                label = "Ulysses",
                icon = Icons.Outlined.Lock,
                onClick = onPreviewUlysses,
                modifier = Modifier
                    .weight(1f)
                    .testTag("preview_rule_a_button"),
            )
            GuardOverlayPreviewChip(
                label = "Breath",
                icon = Icons.Outlined.Air,
                onClick = onPreviewBreathPacer,
                modifier = Modifier
                    .weight(1f)
                    .testTag("preview_rule_b_button"),
            )
            GuardOverlayPreviewChip(
                label = "Cool-Off",
                icon = Icons.Outlined.HourglassTop,
                onClick = onPreviewLimitReached,
                modifier = Modifier
                    .weight(1f)
                    .testTag("preview_rule_c_button"),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!hasNotificationPermission) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(onClick = onEnableNotifications)
                        .testTag("enable_notifications_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Enable Alerts",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onSendTestCheckIn,
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("test_45m_checkin_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Test 45m Check-In",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GuardOverlayPreviewChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AnchorTheme.extendedColors.cardSubtle,
        border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BlockerPermissionsBanner(
    accessibilityEnabled: Boolean,
    overlayGranted: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
) {
    AnchorCard(
        borderColor = AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.55f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = AnchorTheme.extendedColors.alertAccent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Blocker Permissions",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = AnchorTheme.extendedColors.alertContainer,
            ) {
                Text(
                    text = "Action Needed",
                    style = MaterialTheme.typography.labelSmall,
                    color = AnchorTheme.extendedColors.onAlertContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Enable Accessibility and Display Over Other Apps so Anchor can intercept distracting apps with full-screen mindful pauses. Screen content is never read.",
            style = MaterialTheme.typography.bodySmall,
            color = AnchorTheme.extendedColors.mutedText,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PermissionActionPill(
                label = if (accessibilityEnabled) "Accessibility On" else "Enable Accessibility",
                icon = Icons.Outlined.Visibility,
                granted = accessibilityEnabled,
                onClick = onOpenAccessibility,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_accessibility_settings_button"),
            )
            PermissionActionPill(
                label = if (overlayGranted) "Overlay On" else "Enable Overlay",
                icon = Icons.Outlined.Layers,
                granted = overlayGranted,
                onClick = onOpenOverlay,
                modifier = Modifier
                    .weight(1f)
                    .testTag("open_overlay_settings_button"),
            )
        }
    }
}

@Composable
private fun PermissionActionPill(
    label: String,
    icon: ImageVector,
    granted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = if (granted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.primary
        },
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(100.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimary
                },
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RecentSessionsCard(
    sessions: List<FocusSessionRecord>,
) {
    AnchorCard {
        Text(
            text = stringResource(R.string.anchor_sessions_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (sessions.isEmpty()) {
            Text(
                text = "Your completed focus sessions will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = AnchorTheme.extendedColors.mutedText,
            )
        } else {
            sessions.forEachIndexed { index, session ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = AnchorTheme.extendedColors.hairlineBorder,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (session.isUlyssesPact) "Ulysses Pact" else "Standard Focus",
                            style = MaterialTheme.typography.bodySmall,
                            color = AnchorTheme.extendedColors.mutedText,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${session.durationMinutes}m",
                            style = TabularCaptionStyle.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "+${session.clarityXpAwarded} XP",
                            style = TabularCaptionStyle,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalmDigestSummaryCard(
    digest: CalmDigestSummary,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_complete_calm_digest_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsPaused,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Post-Session Calm Digest",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = digest.summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (digest.appCounts.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    digest.appCounts.take(3).forEach { appCount ->
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                        ) {
                            Text(
                                text = "${appCount.appName} · ${appCount.count}",
                                style = TabularCaptionStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

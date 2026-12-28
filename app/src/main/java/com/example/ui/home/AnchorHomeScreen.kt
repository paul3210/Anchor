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
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsPaused
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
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
import com.example.data.local.GatewayScheduleScope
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
import com.example.ui.components.CachedAppIcon
import com.example.ui.components.EditorialBadge
import kotlinx.coroutines.flow.StateFlow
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
    remainingSecondsFlow: StateFlow<Int>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectPreset: (minutes: Int, isCustom: Boolean) -> Unit,
    onSetSessionIntention: (String) -> Unit,
    onToggleUlyssesPact: (Boolean) -> Unit,
    onSelectUlyssesFrictionLevel: (UlyssesFrictionLevel) -> Unit,
    onStartOrResumeTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onSkipRestTimer: () -> Unit,
    onEmergencyBreak: () -> Unit,
    onSetSoundscapeVolume: (Float) -> Unit,
    onToggleAutoStartRest: (Boolean) -> Unit,
    onToggleSundayDigest: (Boolean) -> Unit,
    onPreviewSundayDigest: () -> Unit,
    onResistImpulse: (triggerTag: String, gatewayId: String?) -> Unit,
    onAddGatewaysBatch: (apps: List<Pair<String, String>>, opensLimit: Int, dailyMinutesLimit: Int, pauseSeconds: Int, scheduleScope: GatewayScheduleScope) -> Unit,
    onUpdateGatewaySettings: (gatewayId: String, opensLimit: Int, dailyMinutesLimit: Int, pauseSeconds: Int, scheduleScope: GatewayScheduleScope) -> Unit,
    onRemoveGateway: (id: String) -> Unit,
    onSetProUnlocked: (Boolean) -> Unit,
    onRestoreStreakShield: (Boolean) -> Unit,
    onDismissSessionComplete: () -> Unit,
    onOpenOverlay: (ActiveInterceptionOverlay) -> Unit,
    onShowBanner: (String) -> Unit,
    onResumeSync: () -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Result<Unit>,
    onAccessibilityDisclosureAccepted: () -> Unit,
    soundscapeEngine: SoundscapeEngine,
    modifier: Modifier = Modifier,
) {
    var showQuickImpulseSheet by remember { mutableStateOf(false) }
    var showIntentionDialog by remember { mutableStateOf(false) }
    var editingGateway by remember { mutableStateOf<ImpulseGatewayItem?>(null) }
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
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "home_header", contentType = "header") {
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
                item(key = "home_permissions_banner", contentType = "permissions_banner") {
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

            item(key = "home_timer_hero", contentType = "timer_hero") {
                FocusTimerHeroCard(
                    timerState = uiState.timerState,
                    remainingSecondsFlow = remainingSecondsFlow,
                    sessionIntention = interactive.sessionIntention,
                    selectedPresetMinutes = interactive.selectedPresetMinutes,
                    customDurationMinutes = interactive.customDurationMinutes,
                    isCustomSelected = interactive.isCustomPresetSelected,
                    ulyssesPactEnabled = interactive.ulyssesPactEnabled,
                    ulyssesFrictionLevel = interactive.ulyssesFrictionLevel,
                    isProUnlocked = interactive.isProUnlocked,
                    soundscapeVolume = interactive.soundscapeVolume,
                    autoStartScreenFreeRest = interactive.autoStartScreenFreeRest,
                    onEditIntention = { showIntentionDialog = true },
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
                    onSoundscapeVolumeChange = onSetSoundscapeVolume,
                    onToggleAutoStartRest = onToggleAutoStartRest,
                    onSelectPreset = onSelectPreset,
                    onOpenCustomDuration = { showCustomDurationDialog = true },
                    onToggleUlyssesPact = onToggleUlyssesPact,
                    onSelectUlyssesFrictionLevel = onSelectUlyssesFrictionLevel,
                    onStartOrResume = onStartOrResumeTimer,
                    onPause = onPauseTimer,
                    onSkipRest = onSkipRestTimer,
                    onOpenEmergencyBreak = { showEmergencyBreakDialog = true },
                    onOpenImpulseLog = { showQuickImpulseSheet = true },
                )
            }

            item(key = "home_progress_metrics", contentType = "metrics_row") {
                ProgressMetricsRow(
                    streakDays = interactive.focusIntegrityStreak,
                    clarityXp = interactive.clarityXp,
                    budgetMinutes = uiState.preferences.dailyAttentionBudgetMinutes,
                    usedMinutes = interactive.budgetUsedMinutes,
                    remainingMinutes = uiState.remainingBudgetMinutes,
                    shieldsRemaining = interactive.weeklyShieldsRemaining,
                    shieldsTotal = interactive.weeklyShieldsTotal,
                    onClickShields = { showStreakShieldDialog = true },
                )
            }

            item(key = "home_daily_budget", contentType = "budget_card") {
                DailyBudgetCard(
                    budgetMinutes = uiState.preferences.dailyAttentionBudgetMinutes,
                    usedMinutes = interactive.budgetUsedMinutes,
                    remainingMinutes = uiState.remainingBudgetMinutes,
                    progress = uiState.budgetProgress,
                    activeTriggerTag = uiState.effectiveTriggerTag,
                    resistedImpulses = interactive.resistedImpulses,
                )
            }

            item(key = "home_impulse_gateways", contentType = "gateways_card") {
                ImpulseGatewaysCard(
                    gateways = interactive.gateways,
                    isProUnlocked = interactive.isProUnlocked,
                    onEditGateway = { gateway -> editingGateway = gateway },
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

            item(key = "home_recent_sessions", contentType = "recent_sessions") {
                val recentFour = remember(interactive.recentSessions) {
                    interactive.recentSessions.take(4)
                }
                RecentSessionsCard(sessions = recentFour)
            }

            item(key = "home_bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        if (isScrolled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(AnchorTheme.extendedColors.hairlineBorder.copy(alpha = 0.45f)),
            )
        }
    }

    // Quick "Log an Impulse" Bottom Sheet (Boredom, Stress, FOMO, Habit)
    if (showQuickImpulseSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showQuickImpulseSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            QuickImpulseLogSheetContent(
                onSelectTrigger = { triggerKey ->
                    onResistImpulse(triggerKey, null)
                    showQuickImpulseSheet = false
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
            onAddApps = { apps, limit, minutesCap, pauseSec, scope ->
                showAddGatewayDialog = false
                onAddGatewaysBatch(apps, limit, minutesCap, pauseSec, scope)
            },
        )
    }

    editingGateway?.let { targetGateway ->
        EditGatewayDialog(
            gateway = targetGateway,
            onDismiss = { editingGateway = null },
            onSaveSettings = { newLimit, minutesCap, pauseSec, scope ->
                onUpdateGatewaySettings(targetGateway.id, newLimit, minutesCap, pauseSec, scope)
                editingGateway = null
                onShowBanner("${targetGateway.appName} gateway updated")
            },
        )
    }

    if (showIntentionDialog) {
        IntentionPickerDialog(
            currentIntention = interactive.sessionIntention,
            onDismiss = { showIntentionDialog = false },
            onSave = { intention ->
                onSetSessionIntention(intention)
                showIntentionDialog = false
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
        val completedXp = uiState.sessionCompletedXpAwarded
        AlertDialog(
            onDismissRequest = onDismissSessionComplete,
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    EditorialBadge(
                        text = "+$completedXp CLARITY XP",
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

    // Profile & Sanctuary Settings Sheet
    if (showSettingsSheet) {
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
                isDarkTheme = isDarkTheme,
                isAccessibilityEnabled = isAccessibilityEnabled,
                isOverlayGranted = isOverlayGranted,
                hasNotificationPermission = hasNotificationPermission,
                isNotificationListenerEnabled = isNotificationListenerEnabled,
                isBatteryUnrestricted = isBatteryUnrestricted,
                detectedManufacturer = remember { BatteryOptimizationHelper.detectManufacturerGroup() },
                onSaveDisplayName = onSaveDisplayName,
                onExportBackupJson = onExportBackupJson,
                onImportBackupJson = onImportBackupJson,
                onShowBanner = onShowBanner,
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
                onTestPause = {
                    showSettingsSheet = false
                    when {
                        sampleGateway.hasActiveCooldown() -> onOpenOverlay(
                            ActiveInterceptionOverlay.BreathPacer(sampleGateway, sampleGateway.cooldownUntilMs),
                        )
                        sampleGateway.isLimitReached && !sampleGateway.hasActivePass() -> onOpenOverlay(
                            ActiveInterceptionOverlay.LimitReachedCoolOff(sampleGateway),
                        )
                        else -> onOpenOverlay(ActiveInterceptionOverlay.BreathPacer(sampleGateway))
                    }
                },
                onTest45mCheckIn = {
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
                    showSettingsSheet = false
                    onOpenOverlay(ActiveInterceptionOverlay.UlyssesFocus(sampleGateway.appName))
                },
                onPreviewCoolOff = {
                    showSettingsSheet = false
                    onOpenOverlay(ActiveInterceptionOverlay.LimitReachedCoolOff(limitReachedGateway))
                },
                onToggleAutoStartRest = onToggleAutoStartRest,
                onToggleSundayDigest = onToggleSundayDigest,
                onPreviewSundayDigest = onPreviewSundayDigest,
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
    remainingSecondsFlow: StateFlow<Int>,
    sessionIntention: String,
    selectedPresetMinutes: Int,
    customDurationMinutes: Int,
    isCustomSelected: Boolean,
    ulyssesPactEnabled: Boolean,
    ulyssesFrictionLevel: UlyssesFrictionLevel,
    isProUnlocked: Boolean,
    soundscapeVolume: Float,
    autoStartScreenFreeRest: Boolean,
    onEditIntention: () -> Unit,
    onSelectSoundscape: (FocusSoundscapeOption) -> Unit,
    onSoundscapeVolumeChange: (Float) -> Unit,
    onToggleAutoStartRest: (Boolean) -> Unit,
    onSelectPreset: (minutes: Int, isCustom: Boolean) -> Unit,
    onOpenCustomDuration: () -> Unit,
    onToggleUlyssesPact: (Boolean) -> Unit,
    onSelectUlyssesFrictionLevel: (UlyssesFrictionLevel) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onSkipRest: () -> Unit,
    onOpenEmergencyBreak: () -> Unit,
    onOpenImpulseLog: () -> Unit,
) {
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
                    timerState.isRestMode -> "SCREEN-FREE REST"
                    timerState.isRunning && ulyssesPactEnabled -> "ULYSSES PACT LOCKED"
                    timerState.isRunning -> "SESSION IN PROGRESS"
                    timerState.isPaused -> "SESSION PAUSED"
                    else -> "PREFRONTAL FOCUS"
                },
                dotColor = if (timerState.isRunning && ulyssesPactEnabled && !timerState.isRestMode) {
                    accentDot
                } else {
                    progressColor
                },
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Editable Current Intention badge
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .clickable(onClick = onEditIntention)
                    .testTag("current_intention_badge"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "Intention: $sessionIntention",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 220.dp),
                    )
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit current intention",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FocusTimerDialLeaf(
                timerState = timerState,
                remainingSecondsFlow = remainingSecondsFlow,
                selectedPresetMinutes = selectedPresetMinutes,
                ulyssesPactEnabled = ulyssesPactEnabled,
                onSelectPreset = onSelectPreset,
            )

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

            Spacer(modifier = Modifier.height(8.dp))

            // Optional Auto-Start 5m Screen-Free Rest toggle in Focus settings
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AnchorTheme.extendedColors.cardSubtle,
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SelfImprovement,
                            contentDescription = null,
                            tint = if (autoStartScreenFreeRest) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                AnchorTheme.extendedColors.mutedText
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Auto-Start 5m Screen-Free Rest",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Automatically starts a 5m rest after 25m or 45m focus",
                                style = MaterialTheme.typography.bodySmall,
                                color = AnchorTheme.extendedColors.mutedText,
                            )
                        }
                    }
                    Switch(
                        checked = autoStartScreenFreeRest,
                        onCheckedChange = onToggleAutoStartRest,
                        enabled = !timerState.isActive,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = AnchorTheme.extendedColors.mutedText,
                            uncheckedTrackColor = AnchorTheme.extendedColors.cardBackground,
                        ),
                        modifier = Modifier.testTag("auto_start_rest_switch"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FocusSoundscapeSelectorRow(
                soundscapeVolume = soundscapeVolume,
                isProUnlocked = isProUnlocked,
                onSelectSoundscape = onSelectSoundscape,
                onSoundscapeVolumeChange = onSoundscapeVolumeChange,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons (Start Anchor vs Screen-Free Rest vs Running Pause + Emergency Break)
            if (timerState.isRestMode) {
                OutlinedButton(
                    onClick = onSkipRest,
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("skip_rest_button"),
                ) {
                    Text(
                        text = "End 5m Screen-Free Rest",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else if (!timerState.isActive) {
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
                            text = "Start ${selectedPresetMinutes}m Focus Block",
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
                    .clickable(onClick = onOpenImpulseLog)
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

/**
 * Leaf composable that isolates the 1-second countdown Flow and animated ring draw-phase reads
 * so ticking every second never recomposes FocusTimerHeroCard, Ulysses Pact, or Soundscape controls.
 */
@Composable
private fun FocusTimerDialLeaf(
    timerState: AnchorTimerState,
    remainingSecondsFlow: StateFlow<Int>,
    selectedPresetMinutes: Int,
    ulyssesPactEnabled: Boolean,
    onSelectPreset: (minutes: Int, isCustom: Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val remainingSeconds by remainingSecondsFlow.collectAsStateWithLifecycle()
    val rawProgress = if (timerState.isActive) {
        if (timerState.totalSeconds > 0) {
            (timerState.totalSeconds - remainingSeconds).toFloat() / timerState.totalSeconds.toFloat()
        } else {
            0f
        }
    } else {
        (selectedPresetMinutes.coerceIn(5, 180) / 180f).coerceIn(0.03f, 1f)
    }
    val animatedProgressState = animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(if (timerState.isActive) 400 else 140),
        label = "focus_ring_progress",
    )
    var lastDialMinutes by remember(selectedPresetMinutes) { mutableIntStateOf(selectedPresetMinutes) }

    val trackColor = AnchorTheme.extendedColors.hairlineBorder
    val progressColor = MaterialTheme.colorScheme.primary
    val accentDot = AnchorTheme.extendedColors.alertAccent

    Box(
        modifier = Modifier
            .size(156.dp)
            .pointerInput(timerState.isActive) {
                if (timerState.isActive) return@pointerInput
                val cx = size.width / 2f
                val cy = size.height / 2f
                val updateFromOffset: (Offset) -> Unit = { pos ->
                    val angleRad = atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())
                    var deg = Math.toDegrees(angleRad) + 90.0
                    if (deg < 0.0) deg += 360.0
                    val rawMins = (deg / 360.0) * 180.0
                    val snapped = ((rawMins / 5.0).roundToInt() * 5).coerceIn(5, 180)
                    if (snapped != lastDialMinutes) {
                        lastDialMinutes = snapped
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectPreset(snapped, snapped !in setOf(25, 45, 90))
                    }
                }
                detectDragGestures(
                    onDragStart = { startOffset -> updateFromOffset(startOffset) },
                    onDrag = { change, _ ->
                        change.consume()
                        updateFromOffset(change.position)
                    },
                )
            }
            .testTag("focus_timer_dial"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val progress = animatedProgressState.value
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
            if (progress > 0.001f) {
                drawArc(
                    color = if (ulyssesPactEnabled && timerState.isRunning && !timerState.isRestMode) {
                        accentDot
                    } else {
                        progressColor
                    },
                    startAngle = -90f,
                    sweepAngle = progress * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
            if (!timerState.isActive) {
                val radius = (size.width - strokePx) / 2f
                val thetaRad = Math.toRadians((-90f + progress * 360f).toDouble())
                val thumbX = (size.width / 2f) + (radius * cos(thetaRad)).toFloat()
                val thumbY = (size.height / 2f) + (radius * sin(thetaRad)).toFloat()
                drawCircle(
                    color = accentDot,
                    radius = 6.dp.toPx(),
                    center = Offset(thumbX, thumbY),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatTimerMmSs(remainingSeconds),
                style = TabularDisplayStyle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("focus_timer_readout"),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = when {
                    timerState.isRestMode -> "Rest your eyes"
                    timerState.isRunning && ulyssesPactEnabled -> "Boundary held"
                    timerState.isRunning -> "Stay anchored"
                    timerState.isPaused -> "Paused"
                    else -> "Drag dial · Deep Focus"
                },
                style = MaterialTheme.typography.bodySmall,
                color = AnchorTheme.extendedColors.mutedText,
            )
        }
    }
}

@Composable
private fun FocusSoundscapeSelectorRow(
    soundscapeVolume: Float,
    isProUnlocked: Boolean,
    onSelectSoundscape: (FocusSoundscapeOption) -> Unit,
    onSoundscapeVolumeChange: (Float) -> Unit,
) {
    val activeSoundscape by FocusSoundscapeEngine.activeSoundscape.collectAsStateWithLifecycle()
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
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = activeSoundscape.liveBadgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (activeSoundscape != FocusSoundscapeOption.OFF) {
                    MaterialTheme.colorScheme.primary
                } else {
                    AnchorTheme.extendedColors.mutedText
                },
                maxLines = 1,
                softWrap = false,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_soundscape_selector_row"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FocusSoundscapeOption.entries.forEach { option ->
                val selected = activeSoundscape == option
                val locked = option.isPro && !isProUnlocked
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        AnchorTheme.extendedColors.cardSubtle
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            AnchorTheme.extendedColors.hairlineBorder
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .clickable { onSelectSoundscape(option) }
                        .testTag("soundscape_pill_${option.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (locked) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Anchor Pro",
                                tint = AnchorTheme.extendedColors.alertAccent,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text(
                            text = option.chipLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.VolumeUp,
                contentDescription = "Ambient soundscape volume",
                tint = AnchorTheme.extendedColors.mutedText,
                modifier = Modifier.size(16.dp),
            )
            Slider(
                value = soundscapeVolume,
                onValueChange = onSoundscapeVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = AnchorTheme.extendedColors.hairlineBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("soundscape_volume_slider"),
            )
            Text(
                text = "${(soundscapeVolume * 100).roundToInt()}%",
                style = TabularCaptionStyle,
                color = AnchorTheme.extendedColors.mutedText,
                maxLines = 1,
                softWrap = false,
            )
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
    budgetMinutes: Int,
    usedMinutes: Int,
    remainingMinutes: Int,
    shieldsRemaining: Int,
    shieldsTotal: Int,
    onClickShields: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MetricTile(
            label = "Streak",
            value = "${streakDays}d",
            detail = "$clarityXp XP",
            icon = Icons.Outlined.Spa,
            modifier = Modifier.weight(0.95f),
        )
        MetricTile(
            label = "Budget",
            value = "${formatBudgetDuration(remainingMinutes)} left",
            detail = "${formatBudgetDuration(usedMinutes)} used of ${formatBudgetDuration(budgetMinutes)}",
            icon = Icons.Outlined.HourglassTop,
            modifier = Modifier.weight(1.35f),
        )
        MetricTile(
            label = "Shields",
            value = "$shieldsRemaining/$shieldsTotal",
            detail = "Weekly",
            icon = Icons.Outlined.Shield,
            onClick = onClickShields,
            highlightBorder = true,
            modifier = Modifier
                .weight(0.85f)
                .testTag("weekly_shields_card"),
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    detail: String,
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
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = AnchorTheme.extendedColors.mutedText,
                maxLines = 1,
                softWrap = false,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = TabularMetricStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = AnchorTheme.extendedColors.mutedText,
            maxLines = 2,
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
    onEditGateway: (ImpulseGatewayItem) -> Unit,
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
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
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
                    maxLines = 1,
                    softWrap = false,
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
                onEditLimit = { onEditGateway(gateway) },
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
    onEditLimit: () -> Unit,
    onRemove: () -> Unit,
) {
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
                CachedAppIcon(
                    packageName = gateway.packageName,
                    appName = gateway.appName,
                    size = 36.dp,
                    cornerRadius = 10.dp,
                )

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
                        val capText = if (gateway.dailyMinutesLimit > 0) " · ${gateway.dailyMinutesLimit}m cap" else ""
                        Text(
                            text = "${gateway.opensUsed}/${gateway.opensLimit} opens$capText",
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
                    if (gateway.pauseSeconds != 6 || gateway.scheduleScope != GatewayScheduleScope.ALL_DAY) {
                        Text(
                            text = "${gateway.pauseSeconds}s pause · ${gateway.scheduleScope.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AnchorTheme.extendedColors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditLimit,
                        modifier = Modifier.testTag("edit_gateway_${gateway.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Edit ${gateway.appName} limit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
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

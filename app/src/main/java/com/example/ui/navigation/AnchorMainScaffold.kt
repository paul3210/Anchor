package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Anchor
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.audio.SoundscapeEngine
import com.example.data.local.AttentionRhythmItem
import com.example.data.local.GatewayScheduleScope
import com.example.data.local.PsychologyBlueprint
import com.example.data.local.UlyssesFrictionLevel
import com.example.ui.AnchorUiState
import com.example.ui.circle.CircleScreen
import com.example.ui.home.AnchorHomeScreen
import com.example.ui.insights.InsightsScreen
import com.example.ui.overlays.ActiveInterceptionOverlay
import com.example.ui.rhythms.RhythmsScreen
import com.example.ui.theme.AnchorTheme
import kotlinx.coroutines.flow.StateFlow

enum class AnchorDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
) {
    ANCHOR("route_anchor", R.string.nav_anchor, Icons.Outlined.Anchor, "nav_tab_anchor"),
    RHYTHMS("route_rhythms", R.string.nav_rhythms, Icons.Outlined.Schedule, "nav_tab_rhythms"),
    CIRCLE("route_circle", R.string.nav_circle, Icons.Outlined.Groups, "nav_tab_circle"),
    INSIGHTS("route_insights", R.string.nav_insights, Icons.Outlined.Insights, "nav_tab_insights"),
}

@Composable
fun AnchorMainScaffold(
    uiState: AnchorUiState,
    remainingSecondsFlow: StateFlow<Int>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectPreset: (minutes: Int, isCustom: Boolean) -> Unit,
    onSetSessionIntention: (String) -> Unit,
    onToggleUlyssesPact: (Boolean) -> Unit,
    onSelectUlyssesFrictionLevel: (UlyssesFrictionLevel) -> Unit,
    onStartOrResumeTimer: () -> Unit,
    onStartRoomFocusSession: (Int) -> Unit,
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
    onToggleRhythm: (rhythmId: String, enabled: Boolean) -> Boolean,
    onUpdateRhythmDays: (rhythmId: String, daysActive: Set<Int>) -> Unit,
    onSnoozeRhythm30m: (rhythmId: String, useShield: Boolean, reflectionNote: String) -> Boolean,
    onResumeRhythmSnooze: (rhythmId: String) -> Unit,
    onTogglePreRhythmWarning: (Boolean) -> Unit,
    onSaveRhythm: (AttentionRhythmItem) -> Boolean,
    onDeleteRhythm: (rhythmId: String) -> Unit,
    onAddBlueprint: (PsychologyBlueprint) -> Boolean,
    onDismissSessionComplete: () -> Unit,
    onOpenOverlay: (ActiveInterceptionOverlay) -> Unit,
    onShowBanner: (String) -> Unit,
    onResumeSync: () -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Result<Unit>,
    onPartnerInviteSent: () -> Unit,
    onPairPartnerCode: (String) -> Result<String>,
    onUnpairPartner: () -> Unit,
    onAwardRoomCompletionXp: (String) -> Unit,
    onAccessibilityDisclosureAccepted: () -> Unit,
    soundscapeEngine: SoundscapeEngine,
    onDismissBanner: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AnchorDestination.ANCHOR.route
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.bannerMessage) {
        val message = uiState.bannerMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onDismissBanner()
        }
    }

    val navigateTo: (AnchorDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    AnchorBottomBar(
                        currentRoute = currentRoute,
                        onSelect = navigateTo,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    AnchorNavRail(
                        currentRoute = currentRoute,
                        onSelect = navigateTo,
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = AnchorDestination.ANCHOR.route,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(AnchorDestination.ANCHOR.route) {
                        AnchorHomeScreen(
                            uiState = uiState,
                            remainingSecondsFlow = remainingSecondsFlow,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = onToggleTheme,
                            onSelectPreset = onSelectPreset,
                            onSetSessionIntention = onSetSessionIntention,
                            onToggleUlyssesPact = onToggleUlyssesPact,
                            onSelectUlyssesFrictionLevel = onSelectUlyssesFrictionLevel,
                            onStartOrResumeTimer = onStartOrResumeTimer,
                            onPauseTimer = onPauseTimer,
                            onSkipRestTimer = onSkipRestTimer,
                            onEmergencyBreak = onEmergencyBreak,
                            onSetSoundscapeVolume = onSetSoundscapeVolume,
                            onToggleAutoStartRest = onToggleAutoStartRest,
                            onToggleSundayDigest = onToggleSundayDigest,
                            onPreviewSundayDigest = onPreviewSundayDigest,
                            onResistImpulse = onResistImpulse,
                            onAddGatewaysBatch = onAddGatewaysBatch,
                            onUpdateGatewaySettings = onUpdateGatewaySettings,
                            onRemoveGateway = onRemoveGateway,
                            onSetProUnlocked = onSetProUnlocked,
                            onRestoreStreakShield = onRestoreStreakShield,
                            onDismissSessionComplete = onDismissSessionComplete,
                            onOpenOverlay = onOpenOverlay,
                            onShowBanner = onShowBanner,
                            onResumeSync = onResumeSync,
                            onSaveDisplayName = onSaveDisplayName,
                            onExportBackupJson = onExportBackupJson,
                            onImportBackupJson = onImportBackupJson,
                            onAccessibilityDisclosureAccepted = onAccessibilityDisclosureAccepted,
                            soundscapeEngine = soundscapeEngine,
                        )
                    }
                    composable(AnchorDestination.RHYTHMS.route) {
                        RhythmsScreen(
                            rhythms = uiState.interactive.rhythms,
                            rhythmIntegrityPercent = uiState.interactive.rhythmIntegrityPercent,
                            isProUnlocked = uiState.interactive.isProUnlocked,
                            preRhythmWarningEnabled = uiState.interactive.preRhythmWarningEnabled,
                            weeklyShieldsRemaining = uiState.interactive.weeklyShieldsRemaining,
                            onToggleRhythm = onToggleRhythm,
                            onUpdateRhythmDays = onUpdateRhythmDays,
                            onSnoozeRhythm30m = onSnoozeRhythm30m,
                            onResumeRhythmSnooze = onResumeRhythmSnooze,
                            onTogglePreRhythmWarning = onTogglePreRhythmWarning,
                            onSaveRhythm = onSaveRhythm,
                            onDeleteRhythm = onDeleteRhythm,
                            onAddBlueprint = onAddBlueprint,
                            onSetProUnlocked = onSetProUnlocked,
                        )
                    }
                    composable(AnchorDestination.CIRCLE.route) {
                        CircleScreen(
                            interactive = uiState.interactive,
                            timerState = uiState.timerState,
                            soundscapeEngine = soundscapeEngine,
                            onJoinRoomFocus = onStartRoomFocusSession,
                            onRoomSessionComplete = onAwardRoomCompletionXp,
                            onSetProUnlocked = onSetProUnlocked,
                            onPartnerInviteSent = onPartnerInviteSent,
                            onPairPartnerCode = onPairPartnerCode,
                            onUnpairPartner = onUnpairPartner,
                            onShowBanner = onShowBanner,
                        )
                    }
                    composable(AnchorDestination.INSIGHTS.route) {
                        InsightsScreen(
                            interactive = uiState.interactive,
                            dailyBudgetMinutes = uiState.preferences.dailyAttentionBudgetMinutes,
                            onSetProUnlocked = onSetProUnlocked,
                            onNavigateToFocusHome = { navigateTo(AnchorDestination.ANCHOR) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnchorBottomBar(
    currentRoute: String,
    onSelect: (AnchorDestination) -> Unit,
) {
    Column(
        modifier = Modifier
            .background(AnchorTheme.extendedColors.cardBackground)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = AnchorTheme.extendedColors.hairlineBorder,
        )
        NavigationBar(
            containerColor = AnchorTheme.extendedColors.cardBackground,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            AnchorDestination.entries.forEach { destination ->
                val selected = currentRoute == destination.route
                val label = stringResource(destination.labelRes)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(destination) },
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = label,
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = AnchorTheme.extendedColors.mutedText,
                        unselectedTextColor = AnchorTheme.extendedColors.mutedText,
                    ),
                    modifier = Modifier.testTag(destination.testTag),
                )
            }
        }
    }
}

@Composable
private fun AnchorNavRail(
    currentRoute: String,
    onSelect: (AnchorDestination) -> Unit,
) {
    NavigationRail(
        containerColor = AnchorTheme.extendedColors.cardBackground,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        AnchorDestination.entries.forEach { destination ->
            val selected = currentRoute == destination.route
            val label = stringResource(destination.labelRes)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = label,
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = AnchorTheme.extendedColors.mutedText,
                    unselectedTextColor = AnchorTheme.extendedColors.mutedText,
                ),
                modifier = Modifier.testTag(destination.testTag),
            )
        }
    }
}

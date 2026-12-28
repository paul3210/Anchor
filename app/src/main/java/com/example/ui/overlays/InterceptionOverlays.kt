package com.example.ui.overlays

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ImpulseGatewayItem
import com.example.data.local.UlyssesFrictionLevel
import com.example.ui.components.AnchorCard
import com.example.ui.components.AnchorEmblem
import com.example.ui.components.AnchorPrimaryButton
import com.example.ui.components.EditorialBadge
import com.example.ui.home.EmergencyBreakDialog
import com.example.ui.model.ImpulseTriggerOption
import com.example.ui.model.formatTimerMmSs
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularMetricStyle
import kotlinx.coroutines.delay

sealed interface ActiveInterceptionOverlay {
    data class UlyssesFocus(val targetAppName: String) : ActiveInterceptionOverlay
    data class BreathPacer(
        val gateway: ImpulseGatewayItem,
        val cooldownEndTimestampMs: Long = gateway.cooldownUntilMs,
        val dailyOpenNumber: Int = 1,
        val pauseDurationSeconds: Int = 6,
    ) : ActiveInterceptionOverlay
    data class LimitReachedCoolOff(val gateway: ImpulseGatewayItem) : ActiveInterceptionOverlay
}

fun navigateToAndroidHome(context: Context) {
    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_HOME)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(homeIntent) }
}

/**
 * Full-screen in-app Jetpack Compose overlay implementing Rules A, B, and C
 * in a Google Play Creator Program-compliant architecture (no AccessibilityService).
 */
@Composable
fun InterceptionOverlayHost(
    overlay: ActiveInterceptionOverlay,
    remainingTimerSeconds: Int,
    focusIntegrityStreak: Int,
    ulyssesFrictionLevel: UlyssesFrictionLevel = UlyssesFrictionLevel.MINDFUL,
    initialTrigger: String,
    onReturnToFocusHome: () -> Unit,
    onEmergencyBreakConfirmed: () -> Unit,
    onStepBackWithXp: (triggerTag: String, gatewayId: String) -> Unit,
    onGrantFiveMinPass: (triggerTag: String, gatewayId: String, intention: String) -> Unit,
    onDismiss: () -> Unit,
    enableBackHandler: Boolean = true,
    isSystemOverlay: Boolean = false,
) {
    if (enableBackHandler) {
        BackHandler { onDismiss() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        when (overlay) {
            is ActiveInterceptionOverlay.UlyssesFocus -> {
                UlyssesFocusOverlayContent(
                    targetAppName = overlay.targetAppName,
                    remainingSeconds = remainingTimerSeconds,
                    streakDays = focusIntegrityStreak,
                    frictionLevel = ulyssesFrictionLevel,
                    showDismissPreview = !isSystemOverlay,
                    onReturnToFocus = onReturnToFocusHome,
                    onConfirmBreak = onEmergencyBreakConfirmed,
                    onClosePreview = onDismiss,
                )
            }

            is ActiveInterceptionOverlay.BreathPacer -> {
                BreathPacerOverlayContent(
                    gateway = overlay.gateway,
                    cooldownEndTimestampMs = overlay.cooldownEndTimestampMs,
                    dailyOpenNumber = overlay.dailyOpenNumber,
                    pauseDurationSeconds = overlay.pauseDurationSeconds,
                    initialTrigger = initialTrigger,
                    onStepBack = { trigger -> onStepBackWithXp(trigger, overlay.gateway.id) },
                    onEnterMindfully = { trigger, intention ->
                        onGrantFiveMinPass(trigger, overlay.gateway.id, intention)
                    },
                )
            }

            is ActiveInterceptionOverlay.LimitReachedCoolOff -> {
                LimitReachedOverlayContent(
                    gateway = overlay.gateway,
                    onStepBackToHome = onReturnToFocusHome,
                    onUnlockFiveMinPass = {
                        onGrantFiveMinPass(
                            initialTrigger.ifBlank { ImpulseTriggerOption.HABIT.storageKey },
                            overlay.gateway.id,
                            "",
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun UlyssesFocusOverlayContent(
    targetAppName: String,
    remainingSeconds: Int,
    streakDays: Int,
    frictionLevel: UlyssesFrictionLevel,
    showDismissPreview: Boolean,
    onReturnToFocus: () -> Unit,
    onConfirmBreak: () -> Unit,
    onClosePreview: () -> Unit,
) {
    var showBreakDialog by remember { mutableStateOf(false) }
    val hideEmergencyBreak = frictionLevel == UlyssesFrictionLevel.IRONCLAD

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnchorEmblem(size = 56.dp)
            Spacer(modifier = Modifier.height(16.dp))
            EditorialBadge(
                text = "ULYSSES PACT · $targetAppName BLOCKED",
                dotColor = AnchorTheme.extendedColors.alertAccent,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Your focus boundary is active",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "You asked Anchor to hold this space while you finish your intentional session.",
                style = MaterialTheme.typography.bodyLarge,
                color = AnchorTheme.extendedColors.mutedText,
                textAlign = TextAlign.Center,
            )
        }

        AnchorCard(contentPadding = PaddingValues(28.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = AnchorTheme.extendedColors.alertAccent,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = formatTimerMmSs(remainingSeconds),
                    style = TabularDisplayStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "remaining in session",
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Spa,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${streakDays}-day Focus Integrity",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnchorPrimaryButton(
                text = "Return to Focus",
                onClick = onReturnToFocus,
                testTag = "overlay_return_to_focus_button",
            )
            if (!hideEmergencyBreak) {
                OutlinedButton(
                    onClick = { showBreakDialog = true },
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(1.dp, AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("overlay_emergency_break_button"),
                ) {
                    Text(
                        text = "Emergency Break",
                        style = MaterialTheme.typography.labelLarge,
                        color = AnchorTheme.extendedColors.alertAccent,
                    )
                }
            }
            if (showDismissPreview) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = AnchorTheme.extendedColors.cardSubtle,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(onClick = onClosePreview),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                        Text(
                            text = "Dismiss Preview",
                            style = MaterialTheme.typography.labelMedium,
                            color = AnchorTheme.extendedColors.mutedText,
                        )
                    }
                }
            }
        }
    }

    if (showBreakDialog) {
        EmergencyBreakDialog(
            onDismiss = { showBreakDialog = false },
            onConfirmBreak = {
                showBreakDialog = false
                onConfirmBreak()
            },
            frictionLevel = frictionLevel,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreathPacerOverlayContent(
    gateway: ImpulseGatewayItem,
    cooldownEndTimestampMs: Long,
    dailyOpenNumber: Int,
    pauseDurationSeconds: Int,
    initialTrigger: String,
    onStepBack: (String) -> Unit,
    onEnterMindfully: (triggerTag: String, intention: String) -> Unit,
) {
    val totalPauseSeconds = pauseDurationSeconds.coerceAtLeast(1)
    var secondsRemaining by remember(totalPauseSeconds) { mutableIntStateOf(totalPauseSeconds) }
    var isInhale by remember(totalPauseSeconds) { mutableStateOf(true) }
    var selectedTrigger by remember {
        mutableStateOf(initialTrigger.ifBlank { ImpulseTriggerOption.BOREDOM.storageKey })
    }
    var intentionText by remember { mutableStateOf("") }
    var cooldownSecondsRemaining by remember(cooldownEndTimestampMs) {
        mutableIntStateOf(
            ((cooldownEndTimestampMs - System.currentTimeMillis()).coerceAtLeast(0L) / 1_000L).toInt(),
        )
    }

    LaunchedEffect(cooldownEndTimestampMs) {
        while (cooldownSecondsRemaining > 0) {
            delay(1_000L)
            cooldownSecondsRemaining =
                ((cooldownEndTimestampMs - System.currentTimeMillis()).coerceAtLeast(0L) / 1_000L).toInt()
        }
    }
    val isCooldownActive = cooldownSecondsRemaining > 0
    val isBreathComplete = secondsRemaining == 0
    val hasValidIntention = intentionText.count { !it.isWhitespace() } >= 3
    val isEnterMindfullyEnabled = isBreathComplete && !isCooldownActive && hasValidIntention

    LaunchedEffect(totalPauseSeconds) {
        secondsRemaining = totalPauseSeconds
        isInhale = true
        for (elapsed in 1..totalPauseSeconds) {
            delay(1_000L)
            secondsRemaining = (totalPauseSeconds - elapsed).coerceAtLeast(0)
            isInhale = (elapsed % 6) < 3
        }
    }

    val targetScale = when {
        secondsRemaining == 0 -> 0.72f
        isInhale -> 1.0f
        else -> 0.56f
    }
    val scaleState = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(2_800, easing = FastOutSlowInEasing),
        label = "overlay_breath_scale",
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val hairline = AnchorTheme.extendedColors.hairlineBorder
    val isEscalated = dailyOpenNumber >= 2

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            EditorialBadge(
                text = "${gateway.appName.uppercase()} · ${gateway.opensUsed}/${gateway.opensLimit} OPENS",
                dotColor = AnchorTheme.extendedColors.alertAccent,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Take one physiological breath",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            modifier = Modifier.padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (isEscalated) {
                    AnchorTheme.extendedColors.alertContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isEscalated) {
                        AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    },
                ),
                modifier = Modifier.testTag("overlay_escalation_pill"),
            ) {
                Text(
                    text = "Open #$dailyOpenNumber today • ${totalPauseSeconds}s pause",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isEscalated) {
                        AnchorTheme.extendedColors.onAlertContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val scale = scaleState.value
                    val maxR = size.minDimension / 2f
                    drawCircle(color = hairline.copy(alpha = 0.7f), radius = maxR - 2.dp.toPx(), style = Stroke(1.dp.toPx()))
                    drawCircle(color = primaryContainer.copy(alpha = 0.8f), radius = maxR * (0.45f + 0.50f * scale))
                    drawCircle(color = primaryColor.copy(alpha = 0.25f), radius = maxR * (0.30f + 0.42f * scale))
                    drawCircle(color = primaryColor, radius = maxR * (0.36f + 0.30f * scale), style = Stroke(2.dp.toPx()))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.Air, contentDescription = null, tint = primaryColor, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${secondsRemaining}s", style = TabularMetricStyle, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = when {
                            secondsRemaining == 0 -> "Pause complete"
                            isInhale -> "Inhale slowly..."
                            else -> "Exhale..."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ImpulseTriggerOption.entries.forEach { option ->
                    val active = selectedTrigger == option.storageKey
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else AnchorTheme.extendedColors.cardBackground,
                        border = BorderStroke(
                            if (active) 1.5.dp else 1.dp,
                            if (active) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.hairlineBorder,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedTrigger = option.storageKey },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = stringResource(option.labelRes),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (isBreathComplete) {
                val quickIntentions = remember {
                    listOf("Reply to Message", "Specific Search", "Just Browsing")
                }
                Text(
                    text = "What are you opening ${gateway.appName} for?",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("overlay_intention_checkin_prompt"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    quickIntentions.forEach { option ->
                        val selected = intentionText.trim().equals(option, ignoreCase = true)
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
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .clickable { intentionText = option }
                                .testTag("overlay_intent_chip_${option.lowercase().replace(" ", "_")}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
                if (intentionText.trim().equals("Just Browsing", ignoreCase = true)) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Notice the autopilot loop — stepping back earns +10 XP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.alertAccent,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            AnchorPrimaryButton(
                text = "Step Back (+10 XP)",
                onClick = { onStepBack(selectedTrigger) },
                testTag = "overlay_step_back_button",
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (isCooldownActive) {
                Text(
                    text = "Cool-down active • Next pass in ${formatTimerMmSs(cooldownSecondsRemaining)}",
                    style = TabularCaptionStyle.copy(fontWeight = FontWeight.Medium),
                    color = AnchorTheme.extendedColors.alertAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("overlay_cooldown_countdown"),
                )
            }
            OutlinedTextField(
                value = intentionText,
                onValueChange = { intentionText = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = "State your intention (e.g., Reply to message, 1 tutorial)",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = AnchorTheme.extendedColors.hairlineBorder,
                    focusedContainerColor = AnchorTheme.extendedColors.cardBackground,
                    unfocusedContainerColor = AnchorTheme.extendedColors.cardBackground,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("overlay_pass_intention_input"),
            )
            OutlinedButton(
                onClick = { onEnterMindfully(selectedTrigger, intentionText.trim()) },
                enabled = isEnterMindfullyEnabled,
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (!isEnterMindfullyEnabled) {
                        AnchorTheme.extendedColors.hairlineBorder.copy(alpha = 0.55f)
                    } else {
                        AnchorTheme.extendedColors.hairlineBorder
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("overlay_mindful_pass_button"),
            ) {
                Text(
                    text = "Enter Mindfully (5-Minute Pass)",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (!isEnterMindfullyEnabled) {
                        AnchorTheme.extendedColors.mutedText.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@Composable
private fun LimitReachedOverlayContent(
    gateway: ImpulseGatewayItem,
    onStepBackToHome: () -> Unit,
    onUnlockFiveMinPass: () -> Unit,
) {
    var clipStarted by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(30) }

    LaunchedEffect(clipStarted) {
        if (clipStarted && secondsLeft > 0) {
            while (secondsLeft > 0) {
                delay(1_000L)
                secondsLeft = (secondsLeft - 1).coerceAtLeast(0)
            }
        }
    }

    val unlocked = clipStarted && secondsLeft == 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.HourglassTop,
                contentDescription = null,
                tint = AnchorTheme.extendedColors.alertAccent,
                modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            EditorialBadge(
                text = "DAILY LIMIT REACHED · ${gateway.opensUsed}/${gateway.opensLimit}",
                dotColor = AnchorTheme.extendedColors.alertAccent,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Pause & Cool Off",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "You've reached today's open cap for ${gateway.appName}. Choose to step back or cool off before unlocking a 5-minute pass.",
                style = MaterialTheme.typography.bodyLarge,
                color = AnchorTheme.extendedColors.mutedText,
                textAlign = TextAlign.Center,
            )
        }

        AnchorCard(contentPadding = PaddingValues(20.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EditorialBadge(
                    text = "SIMULATED REWARDED CLIP",
                    dotColor = AnchorTheme.extendedColors.alertAccent,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "00:%02d".format(secondsLeft),
                    style = TabularDisplayStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { (30 - secondsLeft) / 30f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(100.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = AnchorTheme.extendedColors.hairlineBorder,
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (!clipStarted) {
                    OutlinedButton(
                        onClick = { clipStarted = true },
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("limit_start_clip_button"),
                    ) {
                        Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Watch 30s Clip for 5m Pass")
                    }
                } else if (!unlocked) {
                    Text(
                        text = "Cooling off... noticing the urge fade.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                } else {
                    AnchorPrimaryButton(
                        text = "Activate 5m Pass",
                        onClick = onUnlockFiveMinPass,
                        testTag = "limit_activate_pass_button",
                    )
                }
            }
        }

        AnchorPrimaryButton(
            text = "Step Back to Home",
            onClick = onStepBackToHome,
            testTag = "limit_step_back_home_button",
        )
    }
}

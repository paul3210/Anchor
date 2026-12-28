package com.example.ui.home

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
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
import com.example.ui.components.AnchorPrimaryButton
import com.example.ui.components.EditorialBadge
import com.example.ui.model.ImpulseTriggerOption
import com.example.ui.model.formatTimerMmSs
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle
import com.example.ui.theme.TabularMetricStyle
import kotlinx.coroutines.delay

/**
 * Calm 6-second expanding breath pacer sheet used both for "Log an Impulse"
 * and for Impulse Gateway "Test Pause" checks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreathPacerSheetContent(
    gatewayContext: ImpulseGatewayItem?,
    initialTrigger: String,
    onStepBack: (triggerTag: String) -> Unit,
    onEnterMindfully: (triggerTag: String, gatewayId: String?, intention: String) -> Unit,
) {
    var cycleRunId by remember { mutableIntStateOf(0) }
    var secondsRemaining by remember(cycleRunId) { mutableIntStateOf(6) }
    var isInhale by remember(cycleRunId) { mutableStateOf(true) }
    var selectedTrigger by remember {
        mutableStateOf(
            initialTrigger.ifBlank { ImpulseTriggerOption.BOREDOM.storageKey },
        )
    }
    var intentionText by remember { mutableStateOf("") }
    val cooldownEndMs = if (gatewayContext != null && !gatewayContext.hasActivePass()) {
        gatewayContext.cooldownUntilMs
    } else {
        0L
    }
    var cooldownSecondsRemaining by remember(cooldownEndMs) {
        mutableIntStateOf(
            ((cooldownEndMs - System.currentTimeMillis()).coerceAtLeast(0L) / 1_000L).toInt(),
        )
    }

    LaunchedEffect(cooldownEndMs) {
        while (cooldownSecondsRemaining > 0) {
            delay(1_000L)
            cooldownSecondsRemaining =
                ((cooldownEndMs - System.currentTimeMillis()).coerceAtLeast(0L) / 1_000L).toInt()
        }
    }
    val isCooldownActive = cooldownSecondsRemaining > 0
    val isBreathComplete = secondsRemaining == 0
    val hasValidIntention = intentionText.count { !it.isWhitespace() } >= 3
    val isEnterMindfullyEnabled = isBreathComplete && !isCooldownActive && hasValidIntention

    LaunchedEffect(cycleRunId) {
        secondsRemaining = 6
        isInhale = true
        for (elapsed in 1..6) {
            delay(1_000L)
            secondsRemaining = (6 - elapsed).coerceAtLeast(0)
            isInhale = elapsed < 3
        }
    }

    val targetScale = when {
        secondsRemaining == 0 -> 0.72f
        isInhale -> 1.0f
        else -> 0.56f
    }
    val breathScaleState = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 2_800, easing = FastOutSlowInEasing),
        label = "breath_circle_scale",
    )

    val phaseText = when {
        secondsRemaining == 0 -> "Pause complete"
        isInhale -> "Inhale slowly..."
        else -> "Exhale..."
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val hairline = AnchorTheme.extendedColors.hairlineBorder
    val accent = AnchorTheme.extendedColors.alertAccent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EditorialBadge(
            text = if (gatewayContext != null) {
                "${gatewayContext.appName.uppercase()} · ${gatewayContext.opensUsed}/${gatewayContext.opensLimit} OPENS"
            } else {
                "6-SECOND BREATH PACER"
            },
            dotColor = if (gatewayContext != null) accent else primaryColor,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = if (gatewayContext != null) {
                "Pause before ${gatewayContext.appName}"
            } else {
                "Name the urge before acting"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Animated 6-second expanding breath circle
        Box(
            modifier = Modifier.size(164.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val breathScale = breathScaleState.value
                val maxRadius = size.minDimension / 2f
                drawCircle(
                    color = hairline.copy(alpha = 0.7f),
                    radius = maxRadius - 2.dp.toPx(),
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = primaryContainer.copy(alpha = 0.75f),
                    radius = maxRadius * (0.45f + 0.50f * breathScale),
                )
                drawCircle(
                    color = primaryColor.copy(alpha = 0.25f),
                    radius = maxRadius * (0.30f + 0.42f * breathScale),
                )
                drawCircle(
                    color = primaryColor,
                    radius = maxRadius * (0.36f + 0.30f * breathScale),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.Air,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${secondsRemaining}s",
                    style = TabularMetricStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("breath_pacer_countdown"),
                )
                Text(
                    text = phaseText,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = AnchorTheme.extendedColors.mutedText,
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (secondsRemaining == 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .clickable { cycleRunId += 1 }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Breathe again",
                    style = TabularCaptionStyle,
                    color = primaryColor,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "What triggered this urge?",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ImpulseTriggerOption.entries.forEach { option ->
                val active = selectedTrigger == option.storageKey
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        AnchorTheme.extendedColors.cardBackground
                    },
                    border = BorderStroke(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            AnchorTheme.extendedColors.hairlineBorder
                        },
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedTrigger = option.storageKey }
                        .testTag("breath_trigger_${option.name.lowercase()}"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(option.labelRes),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (active) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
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
            val appLabel = gatewayContext?.appName ?: "this app"
            Text(
                text = "What are you opening $appLabel for?",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth(),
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
                            .clickable { intentionText = option },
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
            Spacer(modifier = Modifier.height(14.dp))
        }

        AnchorPrimaryButton(
            text = "Step Back (+10 XP)",
            onClick = { onStepBack(selectedTrigger) },
            testTag = "resist_impulse_button",
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (isCooldownActive) {
            Text(
                text = "Cool-down active • Next pass in ${formatTimerMmSs(cooldownSecondsRemaining)}",
                style = TabularCaptionStyle.copy(fontWeight = FontWeight.Medium),
                color = accent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("sheet_cooldown_countdown"),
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
                .testTag("sheet_pass_intention_input"),
        )

        OutlinedButton(
            onClick = { onEnterMindfully(selectedTrigger, gatewayContext?.id, intentionText.trim()) },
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
                .height(52.dp)
                .testTag("enter_mindfully_button"),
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

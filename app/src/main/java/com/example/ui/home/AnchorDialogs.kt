package com.example.ui.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.apps.GatewayQuickPreset
import com.example.data.apps.InstalledAppsHelper
import com.example.data.apps.LaunchableAppInfo
import com.example.data.local.GatewayScheduleScope
import com.example.data.local.ImpulseGatewayItem
import com.example.data.local.UlyssesFrictionLevel
import com.example.monetization.BillingManager
import com.example.monetization.BillingUiState
import com.example.monetization.MonetizationLocator
import com.example.monetization.ProPlanOption
import com.example.monetization.findActivity
import com.example.ui.components.AnchorCard
import com.example.ui.components.AnchorPrimaryButton
import com.example.ui.components.EditorialBadge
import com.example.ui.model.ImpulseTriggerOption
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle
import com.example.ui.theme.TabularDisplayStyle
import com.example.ui.theme.TabularMetricStyle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Friction modal shown when tapping "Emergency Break" during an active Ulysses Pact.
 * Supports:
 * - MINDFUL: 15-word reflection sentence.
 * - STRICT: 30-second countdown lock + 30-word reflection sentence with paste burst blocking (>2 chars/edit rejected).
 */
@Composable
fun EmergencyBreakDialog(
    onDismiss: () -> Unit,
    onConfirmBreak: () -> Unit,
    frictionLevel: UlyssesFrictionLevel = UlyssesFrictionLevel.MINDFUL,
    isProUnlocked: Boolean = false,
    onOpenPaywall: (() -> Unit)? = null,
) {
    val isStrict = frictionLevel == UlyssesFrictionLevel.STRICT
    val requiredWords = if (isStrict) 30 else 15

    var reflectionText by remember(frictionLevel) { mutableStateOf("") }
    var strictSecondsLeft by remember(frictionLevel) {
        mutableIntStateOf(if (isStrict) 30 else 0)
    }
    var pasteBlockedNotice by remember(frictionLevel) { mutableStateOf(false) }

    val wordCount = remember(reflectionText) {
        reflectionText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
    }
    val isInputUnlocked = !isStrict || strictSecondsLeft == 0
    val canUnlock = isInputUnlocked && wordCount >= requiredWords

    LaunchedEffect(frictionLevel) {
        if (isStrict && strictSecondsLeft > 0) {
            while (strictSecondsLeft > 0) {
                delay(1_000L)
                strictSecondsLeft = (strictSecondsLeft - 1).coerceAtLeast(0)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = AnchorTheme.extendedColors.alertAccent,
                modifier = Modifier.size(26.dp),
            )
        },
        title = {
            Text(
                text = if (isStrict) "Strict Ulysses Pact" else "Mindful Ulysses Pact",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isStrict) {
                        "Wait for the 30-second cool-down, then manually type a 30-word reflection to break early."
                    } else {
                        "You asked your past self to hold this boundary. Type a 15-word reflection to unlock early."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AnchorTheme.extendedColors.mutedText,
                )

                if (isStrict) {
                    AnchorCard(contentPadding = PaddingValues(14.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            EditorialBadge(
                                text = if (isInputUnlocked) "COOL-DOWN COMPLETE" else "STRICT COOL-DOWN",
                                dotColor = if (isInputUnlocked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    AnchorTheme.extendedColors.alertAccent
                                },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "00:%02d".format(strictSecondsLeft),
                                style = TabularMetricStyle,
                                color = if (isInputUnlocked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.testTag("strict_countdown_readout"),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (30 - strictSecondsLeft) / 30f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = AnchorTheme.extendedColors.hairlineBorder,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isInputUnlocked) {
                                    "Reflection input unlocked · pasting disabled"
                                } else {
                                    "Input unlocks in ${strictSecondsLeft}s..."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AnchorTheme.extendedColors.mutedText,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                Text(
                    text = "Start with: \"I am choosing to break my focus commitment right now because...\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )

                OutlinedTextField(
                    value = reflectionText,
                    onValueChange = { incoming ->
                        if (isStrict) {
                            if (!isInputUnlocked) return@OutlinedTextField
                            val addedChars = incoming.length - reflectionText.length
                            if (addedChars > 2) {
                                pasteBlockedNotice = true
                                return@OutlinedTextField
                            }
                            pasteBlockedNotice = false
                        }
                        reflectionText = incoming
                    },
                    enabled = isInputUnlocked,
                    placeholder = {
                        Text(
                            if (isInputUnlocked) {
                                "I am choosing to break my focus commitment right now because..."
                            } else {
                                "Waiting for 30s cool-down to finish..."
                            },
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = AnchorTheme.extendedColors.hairlineBorder,
                        disabledBorderColor = AnchorTheme.extendedColors.hairlineBorder.copy(alpha = 0.6f),
                        focusedContainerColor = AnchorTheme.extendedColors.cardBackground,
                        unfocusedContainerColor = AnchorTheme.extendedColors.cardBackground,
                        disabledContainerColor = AnchorTheme.extendedColors.cardSubtle,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emergency_reflection_input"),
                )

                if (pasteBlockedNotice) {
                    Text(
                        text = "Paste bursts are blocked in Strict mode. Type each word manually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.alertAccent,
                        modifier = Modifier.testTag("strict_paste_blocked_notice"),
                    )
                }

                Text(
                    text = "$wordCount / $requiredWords words",
                    style = TabularCaptionStyle,
                    color = if (canUnlock) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        AnchorTheme.extendedColors.alertAccent
                    },
                    modifier = Modifier.testTag("emergency_word_count"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmBreak,
                enabled = canUnlock,
                modifier = Modifier.testTag("confirm_emergency_break_button"),
            ) {
                Text(
                    text = "Break Commitment",
                    color = if (canUnlock) {
                        AnchorTheme.extendedColors.alertAccent
                    } else {
                        AnchorTheme.extendedColors.mutedText.copy(alpha = 0.5f)
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Stay Anchored",
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
    )
}

@Composable
fun CustomDurationDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var minutes by remember { mutableIntStateOf(initialMinutes.coerceIn(1, 180)) }
    var lastHapticStep by remember { mutableIntStateOf(minutes / 5) }
    var isEditingExact by remember { mutableStateOf(false) }
    var exactDraft by remember(minutes) { mutableStateOf(minutes.toString()) }

    val applyExactInput: () -> Unit = {
        val parsed = exactDraft.trim().toIntOrNull()
        if (parsed != null) {
            minutes = parsed.coerceIn(1, 180)
            lastHapticStep = minutes / 5
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        isEditingExact = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Custom Anchor Duration",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val next = (minutes - 5).coerceAtLeast(1)
                            if (next != minutes) {
                                minutes = next
                                exactDraft = next.toString()
                                lastHapticStep = next / 5
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("custom_duration_decrease"),
                    ) {
                        Text(
                            text = "-5m",
                            style = TabularCaptionStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                exactDraft = minutes.toString()
                                isEditingExact = !isEditingExact
                            }
                            .testTag("custom_duration_value"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "${minutes}m",
                                style = TabularDisplayStyle,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Type exact minutes",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val next = (minutes + 5).coerceAtMost(180)
                            if (next != minutes) {
                                minutes = next
                                exactDraft = next.toString()
                                lastHapticStep = next / 5
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("custom_duration_increase"),
                    ) {
                        Text(
                            text = "+5m",
                            style = TabularCaptionStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isEditingExact) "Enter 1–180 minutes" else "Tap the minute readout to type an exact interval",
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                    textAlign = TextAlign.Center,
                )

                if (isEditingExact) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = exactDraft,
                            onValueChange = { raw ->
                                exactDraft = raw.filter { it.isDigit() }.take(3)
                            },
                            label = { Text("Minutes (1-180)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { applyExactInput() }),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = AnchorTheme.extendedColors.hairlineBorder,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_duration_exact_input"),
                        )
                        OutlinedButton(
                            onClick = applyExactInput,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("custom_duration_apply_exact"),
                        ) {
                            Text("Apply", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Slider(
                    value = minutes.toFloat().coerceIn(5f, 180f),
                    onValueChange = { raw ->
                        val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(5, 180)
                        val newStep = snapped / 5
                        if (newStep != lastHapticStep) {
                            lastHapticStep = newStep
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        minutes = snapped
                        exactDraft = snapped.toString()
                    },
                    valueRange = 5f..180f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = AnchorTheme.extendedColors.hairlineBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_duration_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("5m", style = TabularCaptionStyle, color = AnchorTheme.extendedColors.mutedText)
                    Text("180m", style = TabularCaptionStyle, color = AnchorTheme.extendedColors.mutedText)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val resolved = if (isEditingExact) {
                        exactDraft.trim().toIntOrNull()?.coerceIn(1, 180) ?: minutes
                    } else {
                        minutes
                    }
                    onSave(resolved)
                },
                modifier = Modifier.testTag("custom_duration_confirm_button"),
            ) {
                Text("Set Duration", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AnchorTheme.extendedColors.mutedText)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditGatewayDialog(
    gateway: ImpulseGatewayItem,
    onDismiss: () -> Unit,
    onSaveSettings: (
        opensLimit: Int,
        dailyMinutesLimit: Int,
        pauseSeconds: Int,
        scheduleScope: GatewayScheduleScope,
    ) -> Unit,
) {
    var opensLimit by remember(gateway.id) { mutableIntStateOf(gateway.opensLimit.coerceIn(1, 12)) }
    var dailyMinutesLimit by remember(gateway.id) { mutableIntStateOf(gateway.dailyMinutesLimit.coerceIn(0, 120)) }
    var pauseSeconds by remember(gateway.id) { mutableIntStateOf(gateway.pauseSeconds.coerceIn(6, 15)) }
    var scheduleScope by remember(gateway.id) { mutableStateOf(gateway.scheduleScope) }

    val timeCapOptions = remember { listOf(0, 15, 20, 30, 45) }
    val pauseOptions = remember { listOf(6, 10, 15) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Edit ${gateway.appName} Gateway",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Daily opens limit",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { opensLimit = (opensLimit - 1).coerceAtLeast(1) }) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Decrease limit")
                        }
                        Text(
                            text = "${opensLimit}/day",
                            style = TabularMetricStyle,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        IconButton(onClick = { opensLimit = (opensLimit + 1).coerceAtMost(12) }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Increase limit")
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Daily time cap",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        timeCapOptions.forEach { mins ->
                            GatewayOptionChip(
                                label = if (mins == 0) "Off" else "${mins}m/day",
                                selected = dailyMinutesLimit == mins,
                                onClick = { dailyMinutesLimit = mins },
                                testTag = "edit_gateway_timecap_$mins",
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Breathing pause duration",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pauseOptions.forEach { secs ->
                            GatewayOptionChip(
                                label = "${secs}s",
                                selected = pauseSeconds == secs,
                                onClick = { pauseSeconds = secs },
                                modifier = Modifier.weight(1f),
                                testTag = "edit_gateway_pause_$secs",
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Schedule scope",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GatewayScheduleScope.entries.forEach { scope ->
                            GatewayOptionChip(
                                label = scope.label,
                                selected = scheduleScope == scope,
                                onClick = { scheduleScope = scope },
                                testTag = "edit_gateway_scope_${scope.storageKey.lowercase()}",
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSaveSettings(opensLimit, dailyMinutesLimit, pauseSeconds, scheduleScope) },
                modifier = Modifier.testTag("save_gateway_settings_button"),
            ) {
                Text("Save Settings", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AnchorTheme.extendedColors.mutedText)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntentionPickerDialog(
    currentIntention: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val quickOptions = remember { listOf("Deep Work", "Exam Prep", "Coding", "Reading") }
    var draft by remember(currentIntention) { mutableStateOf(currentIntention) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Current Focus Intention",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Name what deserves your full attention during this focus block.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickOptions.forEach { option ->
                        val selected = draft.trim().equals(option, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                AnchorTheme.extendedColors.cardSubtle
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    AnchorTheme.extendedColors.hairlineBorder
                                },
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .clickable { draft = option }
                                .testTag("intention_chip_${option.lowercase().replace(" ", "_")}"),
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
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 48) draft = it },
                    label = { Text("Custom intention") },
                    placeholder = { Text("e.g., Ship feature spec") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = AnchorTheme.extendedColors.hairlineBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_intention_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(draft.trim().ifEmpty { "Deep Work" }) },
                modifier = Modifier.testTag("save_intention_button"),
            ) {
                Text("Save Intention", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AnchorTheme.extendedColors.mutedText)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickImpulseLogSheetContent(
    onSelectTrigger: (triggerStorageKey: String) -> Unit,
) {
    val triggers = remember {
        listOf(
            "Boredom" to ImpulseTriggerOption.BOREDOM.storageKey,
            "Stress" to ImpulseTriggerOption.STRESS.storageKey,
            "FOMO" to ImpulseTriggerOption.FOMO.storageKey,
            "Habit" to ImpulseTriggerOption.HABIT.storageKey,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        EditorialBadge(
            text = "MINDFUL TRIGGER LOG",
            dotColor = AnchorTheme.extendedColors.alertAccent,
        )
        Text(
            text = "What triggered the urge?",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Tap the cue behind this impulse to record a win (+15 Clarity XP) and update your Distraction Drivers.",
            style = MaterialTheme.typography.bodyMedium,
            color = AnchorTheme.extendedColors.mutedText,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            triggers.forEach { (chipLabel, storageKey) ->
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .clickable { onSelectTrigger(storageKey) }
                        .testTag("quick_impulse_chip_${chipLabel.lowercase()}"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = chipLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GatewayOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
) {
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
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(100.dp))
            .clickable(onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddGatewayDialog(
    onDismiss: () -> Unit,
    onAddApps: (
        apps: List<Pair<String, String>>,
        dailyOpensLimit: Int,
        dailyMinutesLimit: Int,
        pauseSeconds: Int,
        scheduleScope: GatewayScheduleScope,
    ) -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedApps by remember { mutableStateOf<Map<String, LaunchableAppInfo>>(emptyMap()) }
    var activePreset by remember { mutableStateOf<GatewayQuickPreset?>(null) }
    var opensLimit by remember { mutableIntStateOf(4) }
    var dailyMinutesLimit by remember { mutableIntStateOf(20) }
    var pauseSeconds by remember { mutableIntStateOf(6) }
    var scheduleScope by remember { mutableStateOf(GatewayScheduleScope.ALL_DAY) }
    var installedApps by remember { mutableStateOf(InstalledAppsHelper.defaultEntries) }

    LaunchedEffect(Unit) {
        installedApps = InstalledAppsHelper.loadLaunchableApps(context)
    }

    val timeCapOptions = remember { listOf(0, 15, 20, 30, 45) }
    val pauseOptions = remember { listOf(6, 10, 15) }

    val applyQuickPreset: (GatewayQuickPreset) -> Unit = { preset ->
        if (activePreset == preset) {
            activePreset = null
            selectedApps = emptyMap()
        } else {
            activePreset = preset
            val matched = installedApps.filter { InstalledAppsHelper.matchesPreset(it, preset) }
            val resolved = if (matched.isNotEmpty()) {
                matched
            } else {
                when (preset) {
                    GatewayQuickPreset.SOCIAL_MEDIA -> installedApps.filter {
                        it.packageName == "com.instagram.android"
                    }
                    GatewayQuickPreset.SHORT_VIDEO -> installedApps.filter {
                        it.packageName == "com.google.android.youtube" ||
                            it.packageName == "com.zhiliaoapp.musically"
                    }
                    GatewayQuickPreset.GAMES -> emptyList()
                }
            }
            selectedApps = resolved.associateBy { it.packageName }
        }
    }

    val appsToSubmit = remember(selectedApps, searchQuery) {
        when {
            selectedApps.isNotEmpty() -> selectedApps.values.map { it.appLabel to it.packageName }
            searchQuery.isNotBlank() -> listOf(searchQuery.trim() to "")
            else -> emptyList()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Add Impulse Gateway",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Quick-select 1-tap preset chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick presets",
                        style = MaterialTheme.typography.labelMedium,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GatewayQuickPreset.entries.forEach { preset ->
                            GatewayOptionChip(
                                label = preset.label,
                                selected = activePreset == preset,
                                onClick = { applyQuickPreset(preset) },
                                testTag = "gateway_preset_${preset.name.lowercase()}",
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search installed apps") },
                    placeholder = { Text("Filter by app name or package...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = AnchorTheme.extendedColors.mutedText,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = AnchorTheme.extendedColors.mutedText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = AnchorTheme.extendedColors.hairlineBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_gateway_search_input"),
                )

                val filtered = remember(installedApps, searchQuery, selectedApps) {
                    val q = searchQuery.trim()
                    val base = if (q.isEmpty()) {
                        installedApps.take(15)
                    } else {
                        installedApps.filter {
                            it.appLabel.contains(q, ignoreCase = true) ||
                                it.packageName.contains(q, ignoreCase = true)
                        }.take(15)
                    }
                    // Keep preset-selected apps visible at top when search is empty
                    if (q.isEmpty() && selectedApps.isNotEmpty()) {
                        val selectedList = selectedApps.values.toList()
                        (selectedList + base).distinctBy { it.packageName }.take(15)
                    } else {
                        base
                    }
                }

                if (selectedApps.isNotEmpty()) {
                    Text(
                        text = "${selectedApps.size} app(s) selected",
                        style = TabularCaptionStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 176.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(
                        items = filtered,
                        key = { it.packageName },
                        contentType = { "gateway_app_row" },
                    ) { app ->
                        val isSelected = selectedApps.containsKey(app.packageName)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                AnchorTheme.extendedColors.cardBackground
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.hairlineBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    activePreset = null
                                    selectedApps = if (isSelected) {
                                        selectedApps - app.packageName
                                    } else {
                                        selectedApps + (app.packageName to app)
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (app.icon != null) {
                                    androidx.compose.foundation.Image(
                                        bitmap = app.icon,
                                        contentDescription = "${app.appLabel} icon",
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(9.dp)),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = app.appLabel.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = TabularCaptionStyle,
                                        color = AnchorTheme.extendedColors.mutedText,
                                        maxLines = 1,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Daily opens limit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Daily opens limit",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { opensLimit = (opensLimit - 1).coerceAtLeast(1) }) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Decrease limit")
                        }
                        Text(
                            text = "${opensLimit}/day",
                            style = TabularMetricStyle,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        IconButton(onClick = { opensLimit = (opensLimit + 1).coerceAtMost(12) }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Increase limit")
                        }
                    }
                }

                // Daily time cap option
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Daily time cap",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        timeCapOptions.forEach { mins ->
                            GatewayOptionChip(
                                label = if (mins == 0) "Off" else "${mins}m/day",
                                selected = dailyMinutesLimit == mins,
                                onClick = { dailyMinutesLimit = mins },
                                testTag = "add_gateway_timecap_$mins",
                            )
                        }
                    }
                }

                // Custom pause duration chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pause duration",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pauseOptions.forEach { secs ->
                            GatewayOptionChip(
                                label = "${secs}s",
                                selected = pauseSeconds == secs,
                                onClick = { pauseSeconds = secs },
                                modifier = Modifier.weight(1f),
                                testTag = "add_gateway_pause_$secs",
                            )
                        }
                    }
                }

                // Schedule scope chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Schedule scope",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GatewayScheduleScope.entries.forEach { scope ->
                            GatewayOptionChip(
                                label = scope.label,
                                selected = scheduleScope == scope,
                                onClick = { scheduleScope = scope },
                                testTag = "add_gateway_scope_${scope.storageKey.lowercase()}",
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAddApps(appsToSubmit, opensLimit, dailyMinutesLimit, pauseSeconds, scheduleScope)
                },
                enabled = appsToSubmit.isNotEmpty(),
                modifier = Modifier.testTag("confirm_add_gateway_button"),
            ) {
                Text(
                    text = if (appsToSubmit.size > 1) "Add ${appsToSubmit.size} Gateways" else "Add Gateway",
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AnchorTheme.extendedColors.mutedText)
            }
        },
    )
}

/**
 * Calm editorial Anchor Pro Paywall powered by Google Play Billing Library 9.2.1.
 * Displays 6 Pro perks, 3 selectable plan cards framed by weekly cost,
 * Play checkout CTA, and Restore Purchases.
 */
@Composable
fun AnchorProPaywallSheetContent(
    isProUnlocked: Boolean,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val billingManager = MonetizationLocator.billingManager
    val billingUiState: BillingUiState = if (billingManager != null) {
        billingManager.uiState.collectAsStateWithLifecycle().value
    } else {
        remember { BillingUiState() }
    }
    val plans = billingUiState.plans.ifEmpty { BillingManager.defaultPlans() }
    var selectedBasePlanId by remember { mutableStateOf(BillingManager.BASE_PLAN_YEARLY) }
    val selectedPlan = plans.firstOrNull { it.basePlanId == selectedBasePlanId } ?: plans.first()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.WorkspacePremium,
                contentDescription = null,
                tint = AnchorTheme.extendedColors.alertAccent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            EditorialBadge(
                text = if (isProUnlocked) "ANCHOR PRO ACTIVE" else "ANCHOR PRO",
                dotColor = if (isProUnlocked) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.alertAccent,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Protect Every Impulse Loop",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Calm, permanent focus protection with zero banners, zero interruptions, and complete cognitive clarity.",
            style = MaterialTheme.typography.bodyMedium,
            color = AnchorTheme.extendedColors.mutedText,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // All 6 required Pro perks
        PaywallFeatureRow("Unlimited Impulse Gateways (free capped at 3)")
        PaywallFeatureRow("Ironclad Zero-Bypass Ulysses Mode")
        PaywallFeatureRow("Automated Circadian & Ultradian Rhythms")
        PaywallFeatureRow("Multi-Week Emotional Trigger Insights")
        PaywallFeatureRow("Unlimited Focus Soundscapes")
        PaywallFeatureRow("100% Ad-Free Experience")

        Spacer(modifier = Modifier.height(18.dp))

        // 3 selectable plan cards framed by weekly cost
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            plans.forEach { plan ->
                PaywallWeeklyPlanCard(
                    plan = plan,
                    selected = plan.basePlanId == selectedPlan.basePlanId,
                    onClick = { selectedBasePlanId = plan.basePlanId },
                    testTag = "paywall_plan_${plan.basePlanId}",
                )
            }
        }

        if (!billingUiState.statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AnchorTheme.extendedColors.cardSubtle,
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = billingUiState.statusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (isProUnlocked) {
            AnchorPrimaryButton(
                text = "Continue with Anchor Pro",
                onClick = onClose,
                testTag = "paywall_close_button",
            )
        } else {
            AnchorPrimaryButton(
                text = selectedPlan.ctaLabel,
                onClick = {
                    billingManager?.launchPurchaseFlow(
                        activity = context.findActivity(),
                        basePlanId = selectedPlan.basePlanId,
                    )
                },
                testTag = "paywall_subscribe_button",
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { billingManager?.restorePurchases() },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("paywall_restore_purchases_button"),
            ) {
                Text(
                    text = "Restore Purchases",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = "·",
                color = AnchorTheme.extendedColors.mutedText,
            )
            TextButton(
                onClick = onClose,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("paywall_dismiss_button"),
            ) {
                Text(
                    text = "Not Now",
                    style = MaterialTheme.typography.labelLarge,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }
        }
    }
}

@Composable
private fun PaywallFeatureRow(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun PaywallWeeklyPlanCard(
    plan: ProPlanOption,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            AnchorTheme.extendedColors.cardBackground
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
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!plan.badge.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = plan.formattedPrice,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = plan.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = plan.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    )
                    if (!plan.weeklyEquivalent.isNullOrBlank()) {
                        Text(
                            text = plan.weeklyEquivalent,
                            style = TabularMetricStyle,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    ) {
                        Text(
                            text = plan.formattedPrice,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = plan.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = AnchorTheme.extendedColors.mutedText,
                        )
                    }
                    if (!plan.weeklyEquivalent.isNullOrBlank()) {
                        Text(
                            text = plan.weeklyEquivalent,
                            style = TabularMetricStyle,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared subtle upsell link shown underneath every voluntary rewarded prompt.
 */
@Composable
fun SubtleAnchorProLink(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(100.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.WorkspacePremium,
            contentDescription = null,
            tint = AnchorTheme.extendedColors.alertAccent,
            modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Or remove all limits & ads permanently with Anchor Pro",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = AnchorTheme.extendedColors.alertAccent,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Placement 1: Loss-Aversion Streak Shield dialog.
 * Free users may restore 1 shield per week via a voluntary RewardedAd (or 30s fallback);
 * Pro users restore automatically with no limit or ad.
 */
@Composable
fun StreakShieldDialog(
    shieldsRemaining: Int,
    shieldsTotal: Int,
    streakDays: Int,
    isProUnlocked: Boolean = false,
    canRestoreWithAd: Boolean = true,
    onDismiss: () -> Unit,
    onRestoreWithShield: (viaAd: Boolean) -> Unit,
    onOpenPaywall: () -> Unit = {},
) {
    val context = LocalContext.current
    var watchingClip by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(30) }

    LaunchedEffect(isProUnlocked) {
        if (!isProUnlocked) {
            MonetizationLocator.rewardedAdManager?.initializeAsync(isProUnlocked = false)
        }
    }

    LaunchedEffect(watchingClip) {
        if (watchingClip && secondsLeft > 0) {
            while (secondsLeft > 0) {
                delay(1_000L)
                secondsLeft = (secondsLeft - 1).coerceAtLeast(0)
            }
        }
    }

    val needsRestore = shieldsRemaining < shieldsTotal
    val canClaim = when {
        isProUnlocked -> needsRestore
        !canRestoreWithAd -> false
        else -> watchingClip && secondsLeft == 0
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = "Loss-Aversion Streak Shield",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Behavioral research shows a single missed day often causes complete relapse. Streak Shields absorb one off-day so your ${streakDays}-day Focus Integrity stays intact.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AnchorTheme.extendedColors.mutedText,
                )

                HorizontalDivider(color = AnchorTheme.extendedColors.hairlineBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Shields available this week",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "$shieldsRemaining/$shieldsTotal",
                        style = TabularMetricStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                AnchorCard(contentPadding = PaddingValues(14.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when {
                            isProUnlocked -> {
                                EditorialBadge(
                                    text = "PRO UNLIMITED SHIELDS",
                                    dotColor = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (needsRestore) {
                                        "Anchor Pro restores your Streak Shield automatically."
                                    } else {
                                        "All weekly Streak Shields are active and protecting your streak."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AnchorTheme.extendedColors.mutedText,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            !canRestoreWithAd -> {
                                EditorialBadge(
                                    text = "WEEKLY AD CAP REACHED",
                                    dotColor = AnchorTheme.extendedColors.alertAccent,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Weekly ad-restored shield limit reached (1/1 used). Upgrade to Anchor Pro for automatic, unlimited shield protection.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AnchorTheme.extendedColors.mutedText,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                SubtleAnchorProLink(
                                    onClick = {
                                        onDismiss()
                                        onOpenPaywall()
                                    },
                                    testTag = "streak_shield_pro_link",
                                )
                            }

                            !watchingClip -> {
                                EditorialBadge(
                                    text = "VOLUNTARY REWARDED CLIP",
                                    dotColor = AnchorTheme.extendedColors.alertAccent,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Free users can restore 1 shield per week by watching an optional short clip.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AnchorTheme.extendedColors.mutedText,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        val adManager = MonetizationLocator.rewardedAdManager
                                        if (adManager != null) {
                                            adManager.showRewardedOrFallback(
                                                activity = context.findActivity(),
                                                onRewardEarned = { onRestoreWithShield(true) },
                                                onFallbackCountdown = { watchingClip = true },
                                            )
                                        } else {
                                            watchingClip = true
                                        }
                                    },
                                    enabled = needsRestore,
                                    shape = RoundedCornerShape(100.dp),
                                    border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("start_rewarded_clip_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (needsRestore) "Watch Short Clip" else "Shields Full")
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                SubtleAnchorProLink(
                                    onClick = {
                                        onDismiss()
                                        onOpenPaywall()
                                    },
                                    testTag = "streak_shield_pro_link",
                                )
                            }

                            else -> {
                                EditorialBadge(
                                    text = "COOLING-OFF PREVIEW",
                                    dotColor = AnchorTheme.extendedColors.alertAccent,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "00:%02d".format(secondsLeft),
                                    style = TabularMetricStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (30 - secondsLeft) / 30f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(100.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = AnchorTheme.extendedColors.hairlineBorder,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (secondsLeft > 0) {
                                        "Short preview playing..."
                                    } else {
                                        "Reward unlocked! Ready to restore."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (secondsLeft > 0) {
                                        AnchorTheme.extendedColors.mutedText
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                SubtleAnchorProLink(
                                    onClick = {
                                        onDismiss()
                                        onOpenPaywall()
                                    },
                                    testTag = "streak_shield_pro_link",
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onRestoreWithShield(!isProUnlocked) },
                enabled = canClaim,
                modifier = Modifier.testTag("restore_streak_button"),
            ) {
                Text(
                    text = if (isProUnlocked) "Restore Shield (Pro)" else "Restore Shield",
                    color = if (canClaim) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        AnchorTheme.extendedColors.mutedText.copy(alpha = 0.5f)
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AnchorTheme.extendedColors.mutedText)
            }
        },
    )
}

package com.example.ui.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.SoundscapeEngine
import com.example.audio.SoundscapeTrack
import com.example.monetization.MonetizationLocator
import com.example.monetization.findActivity
import com.example.ui.components.AnchorCard
import com.example.ui.components.EditorialBadge
import com.example.ui.home.SubtleAnchorProLink
import com.example.ui.model.formatTimerMmSs
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle
import com.example.ui.theme.TabularMetricStyle
import kotlinx.coroutines.delay

/**
 * Reusable Neural Reset Soundscapes player synthesized natively via AudioTrack.
 * Used both on the Insights tab and inside the Focus Session Complete dialog.
 */
@Composable
fun NeuralSoundscapePlayerCard(
    isProUnlocked: Boolean,
    soundscapeEngine: SoundscapeEngine,
    onRequestPaywall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTrack by remember { mutableStateOf(SoundscapeTrack.BROWN_NOISE) }
    var isPlaying by remember { mutableStateOf(false) }
    var freeUnlockedRemainingSeconds by remember { mutableIntStateOf(0) }
    var showSponsorDialog by remember { mutableStateOf(false) }

    // Stop audio cleanly if card leaves composition
    DisposableEffect(soundscapeEngine) {
        onDispose {
            soundscapeEngine.stop()
        }
    }

    // 10-minute countdown timer for free unlocked sessions
    LaunchedEffect(isPlaying, isProUnlocked) {
        if (isPlaying && !isProUnlocked) {
            while (isPlaying && freeUnlockedRemainingSeconds > 0) {
                delay(1_000L)
                freeUnlockedRemainingSeconds = (freeUnlockedRemainingSeconds - 1).coerceAtLeast(0)
            }
            if (freeUnlockedRemainingSeconds == 0 && !isProUnlocked) {
                isPlaying = false
                soundscapeEngine.stop()
            }
        }
    }

    val startOrTogglePlayback = {
        if (isPlaying) {
            isPlaying = false
            soundscapeEngine.stop()
        } else if (isProUnlocked || freeUnlockedRemainingSeconds > 0) {
            isPlaying = true
            soundscapeEngine.play(selectedTrack)
        } else {
            showSponsorDialog = true
        }
    }

    AnchorCard(modifier = modifier, contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(
                            BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Neural Reset Soundscapes",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = selectedTrack.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (isProUnlocked) {
                    AnchorTheme.extendedColors.alertContainer
                } else {
                    AnchorTheme.extendedColors.cardSubtle
                },
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
            ) {
                Text(
                    text = if (isProUnlocked) {
                        "PRO"
                    } else if (freeUnlockedRemainingSeconds > 0) {
                        formatTimerMmSs(freeUnlockedRemainingSeconds)
                    } else {
                        "10:00"
                    },
                    style = TabularCaptionStyle.copy(fontWeight = FontWeight.Medium),
                    color = if (isProUnlocked) {
                        AnchorTheme.extendedColors.onAlertContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Track selector chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SoundscapeTrack.entries.forEach { track ->
                val selected = track == selectedTrack
                val icon = when (track) {
                    SoundscapeTrack.BROWN_NOISE -> Icons.Outlined.Waves
                    SoundscapeTrack.PINK_NOISE -> Icons.Outlined.GraphicEq
                    SoundscapeTrack.RAIN -> Icons.Outlined.WaterDrop
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        AnchorTheme.extendedColors.cardSubtle
                    },
                    border = BorderStroke(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.hairlineBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selectedTrack = track
                            if (isPlaying) {
                                soundscapeEngine.play(track)
                            }
                        }
                        .testTag("soundscape_track_${track.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.mutedText,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (track) {
                                SoundscapeTrack.BROWN_NOISE -> "Brown"
                                SoundscapeTrack.PINK_NOISE -> "Pink"
                                SoundscapeTrack.RAIN -> "Rain"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Play / Pause control
        Surface(
            shape = RoundedCornerShape(100.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(100.dp))
                .clickable(onClick = startOrTogglePlayback)
                .testTag("soundscape_play_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isPlaying -> "Pause ${selectedTrack.title}"
                        isProUnlocked -> "Play ${selectedTrack.title} · Unlimited"
                        freeUnlockedRemainingSeconds > 0 -> "Resume ${selectedTrack.title} (${formatTimerMmSs(freeUnlockedRemainingSeconds)})"
                        else -> "Play ${selectedTrack.title} (10m)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }

    if (showSponsorDialog) {
        SoundscapeSponsorUnlockDialog(
            trackTitle = selectedTrack.title,
            onDismiss = { showSponsorDialog = false },
            onUnlocked = {
                showSponsorDialog = false
                freeUnlockedRemainingSeconds = 10 * 60
                isPlaying = true
                soundscapeEngine.play(selectedTrack)
            },
            onOpenPaywall = {
                showSponsorDialog = false
                onRequestPaywall()
            },
        )
    }
}

@Composable
private fun SoundscapeSponsorUnlockDialog(
    trackTitle: String,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val context = LocalContext.current
    var clipStarted by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(30) }

    LaunchedEffect(Unit) {
        MonetizationLocator.rewardedAdManager?.initializeAsync(isProUnlocked = false)
    }

    LaunchedEffect(clipStarted) {
        if (clipStarted && secondsLeft > 0) {
            while (secondsLeft > 0) {
                delay(1_000L)
                secondsLeft = (secondsLeft - 1).coerceAtLeast(0)
            }
        }
    }

    val readyToPlay = clipStarted && secondsLeft == 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
        },
        title = {
            Text(
                text = "Unlock $trackTitle",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Watch a 30s sponsor clip to unlock a 10-minute Neural Reset Soundscape.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AnchorTheme.extendedColors.mutedText,
                    textAlign = TextAlign.Center,
                )

                AnchorCard(contentPadding = PaddingValues(14.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        EditorialBadge(
                            text = "VOLUNTARY REWARDED CLIP",
                            dotColor = AnchorTheme.extendedColors.alertAccent,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (!clipStarted) {
                            OutlinedButton(
                                onClick = {
                                    val adManager = MonetizationLocator.rewardedAdManager
                                    if (adManager != null) {
                                        adManager.showRewardedOrFallback(
                                            activity = context.findActivity(),
                                            onRewardEarned = onUnlocked,
                                            onFallbackCountdown = { clipStarted = true },
                                        )
                                    } else {
                                        clipStarted = true
                                    }
                                },
                                shape = RoundedCornerShape(100.dp),
                                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("start_soundscape_clip_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Watch 30s Clip")
                            }
                        } else {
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
                                text = if (secondsLeft > 0) "Playing calm preview..." else "Unlocked! Ready for 10 minutes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (secondsLeft > 0) AnchorTheme.extendedColors.mutedText else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                SubtleAnchorProLink(
                    onClick = onOpenPaywall,
                    testTag = "soundscape_pro_link",
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onUnlocked,
                enabled = readyToPlay,
                modifier = Modifier.testTag("soundscape_unlock_confirm_button"),
            ) {
                Text(
                    text = "Start 10m Audio",
                    color = if (readyToPlay) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.mutedText.copy(alpha = 0.5f),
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

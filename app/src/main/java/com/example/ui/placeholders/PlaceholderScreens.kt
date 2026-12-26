package com.example.ui.placeholders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.entity.AttentionRhythmEntity
import com.example.data.local.entity.TriggerLogEntity
import com.example.ui.components.AnchorCard
import com.example.ui.components.EditorialBadge
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle

@Composable
fun RhythmsPlaceholderScreen(
    rhythms: List<AttentionRhythmEntity>,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_calm_rhythms_1798311630605)
    } else {
        null
    }

    PlaceholderContainer(
        eyebrow = stringResource(R.string.rhythms_eyebrow),
        title = stringResource(R.string.rhythms_title),
        subtitle = stringResource(R.string.rhythms_subtitle),
        icon = Icons.Outlined.Schedule,
        seededNote = stringResource(R.string.placeholder_seeded_note, rhythms.size),
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = AnchorTheme.extendedColors.cardBackground,
            border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
        ) {
            AsyncImage(
                model = R.drawable.img_calm_rhythms_1798311630605,
                contentDescription = stringResource(R.string.rhythms_art_cd),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f)
                    .alpha(if (AnchorTheme.extendedColors.isDark) 0.78f else 1f),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnchorCard {
            Text(
                text = "Seeded Pacts Ready",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))
            rhythms.forEachIndexed { index, rhythm ->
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
                            text = rhythm.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = rhythm.scheduleLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = AnchorTheme.extendedColors.mutedText,
                        )
                    }
                    Text(
                        text = "%02d:%02d–%02d:%02d".format(
                            rhythm.startHour,
                            rhythm.startMinute,
                            rhythm.endHour,
                            rhythm.endMinute,
                        ),
                        style = TabularCaptionStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
fun CirclePlaceholderScreen(
    streakDays: Int,
    modifier: Modifier = Modifier,
) {
    PlaceholderContainer(
        eyebrow = stringResource(R.string.circle_eyebrow),
        title = stringResource(R.string.circle_title),
        subtitle = stringResource(R.string.circle_subtitle),
        icon = Icons.Outlined.Groups,
        seededNote = "Focus Integrity streak synced locally · ${streakDays}d",
        modifier = modifier,
    ) {
        AnchorCard {
            Text(
                text = "Calm Accountability",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "No likes, public rankings, or noisy notifications—only shared presence when honoring your Ulysses Pacts.",
                style = MaterialTheme.typography.bodyMedium,
                color = AnchorTheme.extendedColors.mutedText,
            )
        }
    }
}

@Composable
fun InsightsPlaceholderScreen(
    triggerLogs: List<TriggerLogEntity>,
    clarityXp: Int,
    modifier: Modifier = Modifier,
) {
    val pausedCount = triggerLogs.count { it.pausedBeforeOpen }
    PlaceholderContainer(
        eyebrow = stringResource(R.string.insights_eyebrow),
        title = stringResource(R.string.insights_title),
        subtitle = stringResource(R.string.insights_subtitle),
        icon = Icons.Outlined.Insights,
        seededNote = stringResource(R.string.placeholder_seeded_note, triggerLogs.size),
        modifier = modifier,
    ) {
        AnchorCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Urges Paused",
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                    Text(
                        text = "$pausedCount of ${triggerLogs.size}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Clarity XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                    Text(
                        text = clarityXp.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceholderContainer(
    eyebrow: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    seededNote: String,
    modifier: Modifier = Modifier,
    extraContent: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                    .border(
                        BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                        RoundedCornerShape(14.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            EditorialBadge(
                text = eyebrow,
                dotColor = AnchorTheme.extendedColors.alertAccent,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = AnchorTheme.extendedColors.mutedText,
            )

            Spacer(modifier = Modifier.height(22.dp))

            extraContent()

            Spacer(modifier = Modifier.height(18.dp))

            AnchorCard(contentPadding = PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = seededNote,
                        style = TabularCaptionStyle,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }
            }
        }
    }
}

package com.example.ui.rhythms

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AnchorInteractiveState
import com.example.data.local.AttentionRhythmItem
import com.example.data.local.PsychologyBlueprint
import com.example.ui.components.AnchorCard
import com.example.ui.home.AnchorProPaywallSheetContent
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RhythmsScreen(
    rhythms: List<AttentionRhythmItem>,
    rhythmIntegrityPercent: Int,
    isProUnlocked: Boolean,
    onToggleRhythm: (rhythmId: String, enabled: Boolean) -> Boolean,
    onSaveRhythm: (AttentionRhythmItem) -> Boolean,
    onDeleteRhythm: (rhythmId: String) -> Unit,
    onAddBlueprint: (PsychologyBlueprint) -> Boolean,
    onSetProUnlocked: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showBuilderSheet by remember { mutableStateOf(false) }
    var editingRhythm by remember { mutableStateOf<AttentionRhythmItem?>(null) }
    var showPaywallSheet by remember { mutableStateOf(false) }

    val activeCount = rhythms.count { it.isEnabled }
    val atFreeLimit = !isProUnlocked && activeCount >= AnchorInteractiveState.FREE_ACTIVE_RHYTHM_LIMIT

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_calm_rhythms_1798311630605)
    } else {
        null
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header & Rhythm Integrity Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.rhythms_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = AnchorTheme.extendedColors.mutedText,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Attention Rhythms",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    RhythmIntegrityPill(percent = rhythmIntegrityPercent)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Align your digital boundaries with your brain's natural cognitive cycles.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AnchorTheme.extendedColors.mutedText,
                )

                Spacer(modifier = Modifier.height(14.dp))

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
                            .aspectRatio(16f / 5.4f)
                            .alpha(if (AnchorTheme.extendedColors.isDark) 0.78f else 1f),
                    )
                }
            }

            // Section header: Active Boundary Schedules
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Boundary Schedules",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = if (atFreeLimit) {
                            AnchorTheme.extendedColors.alertContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                    ) {
                        Text(
                            text = if (isProUnlocked) {
                                "$activeCount active · Pro"
                            } else {
                                "$activeCount/1 free active"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (atFreeLimit) {
                                AnchorTheme.extendedColors.onAlertContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (rhythms.isEmpty()) {
                item {
                    AnchorCard {
                        Text(
                            text = "No schedules yet. Add a Psychology Blueprint below or craft your own rhythm.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AnchorTheme.extendedColors.mutedText,
                        )
                    }
                }
            } else {
                items(rhythms, key = { it.id }) { rhythm ->
                    RhythmScheduleCard(
                        rhythm = rhythm,
                        onClickCard = {
                            editingRhythm = rhythm
                            showBuilderSheet = true
                        },
                        onToggle = { enabled ->
                            val allowed = onToggleRhythm(rhythm.id, enabled)
                            if (!allowed) showPaywallSheet = true
                        },
                    )
                }
            }

            // Full-width outlined "+ Create Custom Attention Rhythm"
            item {
                OutlinedButton(
                    onClick = {
                        if (atFreeLimit) {
                            showPaywallSheet = true
                        } else {
                            editingRhythm = null
                            showBuilderSheet = true
                        }
                    },
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(
                        1.dp,
                        if (atFreeLimit) {
                            AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("create_custom_rhythm_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = if (atFreeLimit) {
                            AnchorTheme.extendedColors.alertAccent
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (atFreeLimit) {
                            "Create Custom Rhythm (Pro)"
                        } else {
                            "Create Custom Rhythm"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (atFreeLimit) {
                            AnchorTheme.extendedColors.alertAccent
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Psychology Blueprints section
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Psychology Blueprints",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Science-backed 1-tap boundary templates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }

            items(PsychologyBlueprint.catalog, key = { it.id }) { blueprint ->
                val alreadyAdded = rhythms.any {
                    it.title.equals(blueprint.title, ignoreCase = true)
                }
                BlueprintDashedCard(
                    blueprint = blueprint,
                    alreadyAdded = alreadyAdded,
                    onAdd = {
                        val allowed = onAddBlueprint(blueprint)
                        if (!allowed) showPaywallSheet = true
                    },
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showBuilderSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBuilderSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            RhythmBuilderSheetContent(
                editingItem = editingRhythm,
                onSave = { item ->
                    val saved = onSaveRhythm(item)
                    showBuilderSheet = false
                    if (!saved) showPaywallSheet = true
                },
                onDelete = editingRhythm?.let { existing ->
                    { id ->
                        onDeleteRhythm(id)
                        showBuilderSheet = false
                    }
                },
            )
        }
    }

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
                isProUnlocked = isProUnlocked,
                onClose = { showPaywallSheet = false },
            )
        }
    }
}

@Composable
private fun RhythmIntegrityPill(percent: Int) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.testTag("rhythm_integrity_pill"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = "RHYTHM INTEGRITY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RhythmScheduleCard(
    rhythm: AttentionRhythmItem,
    onClickCard: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val icon = rhythmIconFor(rhythm.iconKey)
    val iconTint = if (rhythm.isEnabled) {
        MaterialTheme.colorScheme.primary
    } else {
        AnchorTheme.extendedColors.mutedText
    }

    AnchorCard(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClickCard)
            .testTag("rhythm_card_${rhythm.id}"),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (rhythm.isEnabled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            AnchorTheme.extendedColors.cardSubtle
                        },
                    )
                    .border(
                        BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            ) {
                Text(
                    text = rhythm.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = rhythm.timeWindowLabel,
                    style = TabularCaptionStyle,
                    color = AnchorTheme.extendedColors.mutedText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Switch(
                checked = rhythm.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = AnchorTheme.extendedColors.mutedText,
                    uncheckedTrackColor = AnchorTheme.extendedColors.cardSubtle,
                    uncheckedBorderColor = AnchorTheme.extendedColors.hairlineBorder,
                ),
                modifier = Modifier.testTag("rhythm_switch_${rhythm.id}"),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val isStrictLock = rhythm.frictionLevel == AttentionRhythmItem.FRICTION_ULYSSES
            RhythmTagPill(
                text = if (isStrictLock) "Strict Lock" else "6s Breath",
                isAccent = isStrictLock,
            )
            RhythmTagPill(text = rhythm.daysLabel)
            rhythm.neuroscienceTags.forEach { tag ->
                RhythmTagPill(text = tag)
            }
            RhythmTagPill(
                text = "${rhythm.blockedApps.size} apps restricted",
                isAccent = false,
            )
        }
    }
}

@Composable
private fun BlueprintDashedCard(
    blueprint: PsychologyBlueprint,
    alreadyAdded: Boolean,
    onAdd: () -> Unit,
) {
    val dashColor = AnchorTheme.extendedColors.hairlineBorder
    val icon = rhythmIconFor(blueprint.iconKey)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AnchorTheme.extendedColors.cardSubtle)
            .drawBehind {
                val stroke = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                )
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = stroke,
                )
            }
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = blueprint.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = blueprint.timeWindowLabel,
                    style = TabularCaptionStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = blueprint.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (alreadyAdded) {
                    AnchorTheme.extendedColors.cardBackground
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                border = BorderStroke(
                    1.dp,
                    if (alreadyAdded) {
                        AnchorTheme.extendedColors.hairlineBorder
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    },
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .clickable(enabled = !alreadyAdded, onClick = onAdd)
                    .testTag("add_blueprint_${blueprint.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (alreadyAdded) Icons.Outlined.Check else Icons.Outlined.Add,
                        contentDescription = null,
                        tint = if (alreadyAdded) {
                            AnchorTheme.extendedColors.mutedText
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (alreadyAdded) "Added" else "Add",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (alreadyAdded) {
                            AnchorTheme.extendedColors.mutedText
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RhythmTagPill(
    text: String,
    isAccent: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = if (isAccent) {
            AnchorTheme.extendedColors.alertContainer
        } else {
            AnchorTheme.extendedColors.cardSubtle
        },
        border = BorderStroke(
            1.dp,
            if (isAccent) {
                AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.3f)
            } else {
                AnchorTheme.extendedColors.hairlineBorder
            },
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (isAccent) {
                AnchorTheme.extendedColors.onAlertContainer
            } else {
                AnchorTheme.extendedColors.mutedText
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

private fun rhythmIconFor(key: String): ImageVector = when (key) {
    "sun" -> Icons.Outlined.WbSunny
    "bolt" -> Icons.Outlined.Bolt
    "spa" -> Icons.Outlined.Spa
    "moon" -> Icons.Outlined.Bedtime
    else -> Icons.Outlined.Schedule
}

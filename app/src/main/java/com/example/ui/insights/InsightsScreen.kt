package com.example.ui.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.audio.SoundscapeEngine
import com.example.data.local.AnchorInteractiveState
import com.example.data.local.ImpulseGatewayItem
import com.example.data.usage.UsageInsightsSnapshot
import com.example.data.usage.UsageStatsHelper
import com.example.ui.components.AnchorCard
import com.example.ui.components.EditorialBadge
import com.example.ui.home.AnchorProPaywallSheetContent
import com.example.ui.model.ImpulseTriggerOption
import com.example.ui.model.formatBudgetDuration
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle
import com.example.ui.theme.TabularMetricStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    interactive: AnchorInteractiveState,
    dailyBudgetMinutes: Int,
    soundscapeEngine: SoundscapeEngine,
    onSetProUnlocked: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isWeekly by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableStateOf(0) }
    var snapshot by remember { mutableStateOf(UsageInsightsSnapshot.fallbackPreview(isWeekly = false)) }
    var showPaywallSheet by remember { mutableStateOf(false) }

    // Re-check Usage Access permission automatically when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isWeekly, refreshTick) {
        snapshot = UsageStatsHelper.loadUsageInsights(context, isWeekly)
    }

    val periodBudget = if (isWeekly) dailyBudgetMinutes * 7 else dailyBudgetMinutes
    val periodResisted = if (isWeekly) interactive.resistedImpulses * 3 else interactive.resistedImpulses
    val periodTimeSaved = if (isWeekly) interactive.estimatedTimeSavedMinutes * 3 else interactive.estimatedTimeSavedMinutes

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
            // Usage Access Privacy Banner (shown when permission not yet granted)
            if (!snapshot.isPermissionGranted) {
                item {
                    UsageAccessBanner(
                        onGrantClick = { UsageStatsHelper.openUsageAccessSettings(context) },
                    )
                }
            }

            // Header + Today / Week Segmented Toggle
            item {
                Text(
                    text = stringResource(R.string.insights_eyebrow),
                    style = MaterialTheme.typography.labelSmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Attention Insights",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Cognitive patterns and habit loop diagnostics.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AnchorTheme.extendedColors.mutedText,
                )
                Spacer(modifier = Modifier.height(14.dp))
                TodayWeekSegmentedToggle(
                    isWeekly = isWeekly,
                    onSelect = { isWeekly = it },
                )
            }

            // 2x2 Diagnostic Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DiagnosticCard(
                            title = "Screen Time",
                            value = formatBudgetDuration(snapshot.totalScreenTimeMinutes),
                            subtitle = "vs ${formatBudgetDuration(periodBudget)} goal",
                            icon = Icons.Outlined.Timer,
                            accentColor = if (snapshot.totalScreenTimeMinutes > periodBudget) {
                                AnchorTheme.extendedColors.alertAccent
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        DiagnosticCard(
                            title = "Fragmentation",
                            value = snapshot.fragmentationLevel,
                            subtitle = "${snapshot.totalPickups} pickups · ${snapshot.shortCompulsivePickups} <2m",
                            icon = Icons.Outlined.PhonelinkLock,
                            accentColor = when (snapshot.fragmentationLevel) {
                                "High" -> AnchorTheme.extendedColors.alertAccent
                                "Moderate" -> AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.85f)
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DiagnosticCard(
                            title = "Resisted Impulses",
                            value = periodResisted.toString(),
                            subtitle = "${interactive.impulseResistanceRatePercent}% step-back rate",
                            icon = Icons.Outlined.Shield,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        DiagnosticCard(
                            title = "Time Saved",
                            value = formatBudgetDuration(periodTimeSaved),
                            subtitle = "Focus + resisted time",
                            icon = Icons.Outlined.Schedule,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }

            // Distraction Drivers Card (Emotional Trigger Breakdown)
            item {
                DistractionDriversCard(
                    triggerCounts = interactive.triggerCounts,
                    isWeekly = isWeekly,
                    isProUnlocked = interactive.isProUnlocked,
                    onRequestPaywall = { showPaywallSheet = true },
                )
            }

            // Impulse Gate Impact List
            item {
                ImpulseGateImpactCard(
                    gateways = interactive.gateways,
                    usageEntries = snapshot.perAppUsage,
                    isWeekly = isWeekly,
                    resolveIcon = { name -> UsageStatsHelper.resolveKnownAppIcon(context, name) },
                )
            }

            // Neural Reset Soundscapes Player
            item {
                NeuralSoundscapePlayerCard(
                    isProUnlocked = interactive.isProUnlocked,
                    soundscapeEngine = soundscapeEngine,
                    onRequestPaywall = { showPaywallSheet = true },
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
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
                isProUnlocked = interactive.isProUnlocked,
                onClose = { showPaywallSheet = false },
            )
        }
    }
}

@Composable
private fun UsageAccessBanner(onGrantClick: () -> Unit) {
    AnchorCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Connect Real Screen Time",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Grant Usage Access for live device screen time & pickups—all data stays private on your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onGrantClick,
            shape = RoundedCornerShape(100.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("grant_usage_access_button"),
        ) {
            Text(
                text = "Grant Access",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun TodayWeekSegmentedToggle(
    isWeekly: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = AnchorTheme.extendedColors.cardBackground,
        border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(4.dp)) {
            SegmentButton(
                label = "Today",
                selected = !isWeekly,
                onClick = { onSelect(false) },
                modifier = Modifier.weight(1f).testTag("insights_toggle_today"),
            )
            SegmentButton(
                label = "Week",
                selected = isWeekly,
                onClick = { onSelect(true) },
                modifier = Modifier.weight(1f).testTag("insights_toggle_week"),
            )
        }
    }
}

@Composable
private fun SegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(100.dp))
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else AnchorTheme.extendedColors.mutedText,
            )
        }
    }
}

@Composable
private fun DiagnosticCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    AnchorCard(
        modifier = modifier,
        contentPadding = PaddingValues(15.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = TabularMetricStyle,
            color = accentColor,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = TabularCaptionStyle,
            color = AnchorTheme.extendedColors.mutedText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DistractionDriversCard(
    triggerCounts: Map<String, Int>,
    isWeekly: Boolean,
    isProUnlocked: Boolean,
    onRequestPaywall: () -> Unit,
) {
    val keys = ImpulseTriggerOption.entries.map { it.storageKey }
    val multiplier = if (isWeekly) 3 else 1
    val values = keys.map { key -> key to ((triggerCounts[key] ?: 0) * multiplier) }
    val total = values.sumOf { it.second }.coerceAtLeast(1)

    AnchorCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Distraction Drivers",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = if (isWeekly) "7 days" else "Today",
                style = TabularCaptionStyle,
                color = AnchorTheme.extendedColors.mutedText,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        values.forEachIndexed { index, (label, count) ->
            val pct = ((count.toFloat() / total.toFloat()) * 100f).toInt()
            val barColor = if (index % 2 == 0) {
                MaterialTheme.colorScheme.primary
            } else {
                AnchorTheme.extendedColors.alertAccent
            }

            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "$pct% ($count)",
                        style = TabularCaptionStyle,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(AnchorTheme.extendedColors.hairlineBorder.copy(alpha = 0.7f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((count.toFloat() / total.toFloat()).coerceIn(0.03f, 1f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(barColor),
                    )
                }
            }
        }

        HorizontalDivider(color = AnchorTheme.extendedColors.hairlineBorder)
        Spacer(modifier = Modifier.height(12.dp))

        if (isProUnlocked) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Multi-Week Trigger Trend",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Boredom & Waiting impulses down 24% vs last month.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                EditorialBadge(text = "PRO", dotColor = AnchorTheme.extendedColors.alertAccent)
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AnchorTheme.extendedColors.cardSubtle,
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onRequestPaywall)
                    .testTag("historical_trends_pro_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Outlined.WorkspacePremium,
                            contentDescription = null,
                            tint = AnchorTheme.extendedColors.alertAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Multi-week historical trigger trends",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = AnchorTheme.extendedColors.alertContainer,
                    ) {
                        Text(
                            text = "ANCHOR PRO",
                            style = MaterialTheme.typography.labelSmall,
                            color = AnchorTheme.extendedColors.onAlertContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImpulseGateImpactCard(
    gateways: List<ImpulseGatewayItem>,
    usageEntries: List<com.example.data.usage.AppUsageEntry>,
    isWeekly: Boolean,
    resolveIcon: (String) -> ImageBitmap?,
) {
    val multiplier = if (isWeekly) 4 else 1
    val maxResisted = gateways.maxOfOrNull { it.resistedCount * multiplier }?.coerceAtLeast(1) ?: 1

    AnchorCard {
        Text(
            text = "Impulse Gate Impact",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Resisted opens and estimated minutes reclaimed per app.",
            style = MaterialTheme.typography.bodySmall,
            color = AnchorTheme.extendedColors.mutedText,
        )
        Spacer(modifier = Modifier.height(14.dp))

        gateways.forEachIndexed { index, gw ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = AnchorTheme.extendedColors.hairlineBorder,
                )
            }
            val matchedUsage = usageEntries.firstOrNull {
                it.appLabel.equals(gw.appName, ignoreCase = true)
            }
            val iconBitmap = matchedUsage?.icon ?: remember(gw.appName) { resolveIcon(gw.appName) }
            val resisted = gw.resistedCount * multiplier
            val minutesSaved = resisted * 6

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = "${gw.appName} icon",
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(
                                BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                                RoundedCornerShape(10.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = gw.appName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = gw.appName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "$resisted resisted · ${minutesSaved}m saved",
                            style = TabularCaptionStyle,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(AnchorTheme.extendedColors.hairlineBorder.copy(alpha = 0.7f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((resisted.toFloat() / maxResisted.toFloat()).coerceIn(0.05f, 1f))
                                .height(7.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
    }
}

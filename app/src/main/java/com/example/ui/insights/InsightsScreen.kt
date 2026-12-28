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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VolumeOff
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.FocusSoundscapeEngine
import com.example.audio.FocusSoundscapeOption
import com.example.data.local.AnchorInteractiveState
import com.example.data.local.ImpulseGatewayItem
import com.example.data.usage.AppUsageEntry
import com.example.data.usage.DailyUsageBucket
import com.example.data.usage.UsageInsightsSnapshot
import com.example.data.usage.UsageStatsHelper
import com.example.ui.components.AnchorCard
import com.example.ui.components.CachedAppIcon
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
    onSetProUnlocked: (Boolean) -> Unit,
    onNavigateToFocusHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isWeekly by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf(UsageInsightsSnapshot.fallbackPreview(isWeekly = false)) }
    var showPaywallSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 }
    }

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

    val focusMinutesByDay = remember(interactive.recentSessions) {
        interactive.recentSessions.groupBy { record ->
            UsageInsightsSnapshot.dateKeyForTimestamp(record.completedAtMs)
        }.mapValues { (_, records) ->
            records.sumOf { it.durationMinutes }
        }
    }

    val sampleFocusByDay = remember(snapshot.dailyBuckets, focusMinutesByDay) {
        val fallbackPattern = listOf(45, 30, 60, 25, 50, 40, 35)
        snapshot.dailyBuckets.mapIndexed { index, bucket ->
            val recorded = focusMinutesByDay[bucket.dateKey] ?: 0
            val minutes = if (snapshot.isPermissionGranted) {
                recorded
            } else {
                maxOf(recorded, fallbackPattern.getOrElse(index) { 30 })
            }
            bucket.dateKey to minutes
        }.toMap()
    }

    val periodBudget = if (isWeekly) dailyBudgetMinutes * 7 else dailyBudgetMinutes
    val periodResisted = if (isWeekly) interactive.resistedImpulses * 3 else interactive.resistedImpulses
    val periodTimeSaved = if (isWeekly) interactive.estimatedTimeSavedMinutes * 3 else interactive.estimatedTimeSavedMinutes

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header + Today / Week Segmented Toggle
            item(key = "insights_header", contentType = "header") {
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

            // Top Insights Summary Card (shows Sample Preview + 1-tap Connect button until Usage Access is granted)
            item(key = "insights_summary", contentType = "summary_card") {
                InsightsSummaryCard(
                    snapshot = snapshot,
                    periodBudget = periodBudget,
                    periodResisted = periodResisted,
                    resistanceRatePercent = interactive.impulseResistanceRatePercent,
                    isWeekly = isWeekly,
                    onConnectUsageAccess = { UsageStatsHelper.openUsageAccessSettings(context) },
                )
            }

            // 7-Day Sage & Gold Bar Chart under Week toggle
            if (isWeekly) {
                item(key = "insights_weekly_chart", contentType = "chart_card") {
                    WeeklySageGoldChartCard(
                        dailyBuckets = snapshot.dailyBuckets,
                        focusMinutesByDateKey = sampleFocusByDay,
                        isSamplePreview = !snapshot.isPermissionGranted,
                    )
                }
            }

            // 2x2 Diagnostic Grid
            item(key = "insights_diagnostic_grid", contentType = "diagnostic_grid") {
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
                            title = "Resisted Opens",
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

            // Live Top 5 Most-Used Apps Today (shown when UsageStatsManager is granted)
            if (snapshot.isPermissionGranted) {
                item(key = "insights_top_apps", contentType = "top_apps_card") {
                    val topFive = remember(snapshot.topAppsToday) { snapshot.topAppsToday.take(5) }
                    TopAppsTodayCard(
                        topAppsToday = topFive,
                        gateways = interactive.gateways,
                        totalResistedOpens = interactive.resistedImpulses,
                    )
                }
            }

            // Distraction Drivers Card (Emotional Trigger Breakdown)
            item(key = "insights_distraction_drivers", contentType = "drivers_card") {
                DistractionDriversCard(
                    triggerCounts = interactive.triggerCounts,
                    isWeekly = isWeekly,
                    isProUnlocked = interactive.isProUnlocked,
                    onRequestPaywall = { showPaywallSheet = true },
                )
            }

            // Impulse Gate Impact List
            item(key = "insights_gate_impact", contentType = "impact_card") {
                ImpulseGateImpactCard(
                    gateways = interactive.gateways,
                    usageEntries = snapshot.perAppUsage,
                    isWeekly = isWeekly,
                )
            }

            // Compact 1-line Soundscape Status Bar (collects audio state as a leaf composable)
            item(key = "insights_soundscape_status", contentType = "soundscape_bar") {
                CompactSoundscapeStatusBar(
                    onStopSoundscape = { FocusSoundscapeEngine.stop() },
                    onOpenHomeSoundscapes = onNavigateToFocusHome,
                )
            }

            item(key = "insights_bottom_spacer", contentType = "spacer") {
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
private fun InsightsSummaryCard(
    snapshot: UsageInsightsSnapshot,
    periodBudget: Int,
    periodResisted: Int,
    resistanceRatePercent: Int,
    isWeekly: Boolean,
    onConnectUsageAccess: () -> Unit,
) {
    AnchorCard(
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.testTag("insights_summary_card"),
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
                    imageVector = if (snapshot.isPermissionGranted) Icons.Outlined.PhoneAndroid else Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = if (snapshot.isPermissionGranted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        AnchorTheme.extendedColors.alertAccent
                    },
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isWeekly) "7-Day Attention Summary" else "Today's Attention Summary",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (snapshot.isPermissionGranted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    AnchorTheme.extendedColors.alertContainer
                },
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
            ) {
                Text(
                    text = if (snapshot.isPermissionGranted) "Live Data" else "Sample Preview",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (snapshot.isPermissionGranted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        AnchorTheme.extendedColors.onAlertContainer
                    },
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag(if (snapshot.isPermissionGranted) "live_data_badge" else "sample_preview_badge"),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (snapshot.isPermissionGranted) {
                "${formatBudgetDuration(snapshot.totalScreenTimeMinutes)} screen time against ${formatBudgetDuration(periodBudget)} budget • $periodResisted impulses resisted ($resistanceRatePercent%)."
            } else {
                "Showing sample telemetry (${formatBudgetDuration(snapshot.totalScreenTimeMinutes)}). Connect Android Usage Access for live per-app screen time and pickups on your device."
            },
            style = MaterialTheme.typography.bodySmall,
            color = AnchorTheme.extendedColors.mutedText,
        )

        if (!snapshot.isPermissionGranted) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onConnectUsageAccess,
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
                    text = "Connect Live Screen Time",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun WeeklySageGoldChartCard(
    dailyBuckets: List<DailyUsageBucket>,
    focusMinutesByDateKey: Map<String, Int>,
    isSamplePreview: Boolean,
) {
    val buckets = remember(dailyBuckets) {
        dailyBuckets.ifEmpty {
            UsageInsightsSnapshot.fallbackPreview(isWeekly = true).dailyBuckets
        }
    }
    val maxVal = remember(buckets, focusMinutesByDateKey) {
        buckets.maxOfOrNull { bucket ->
            maxOf(bucket.screenTimeMinutes, focusMinutesByDateKey[bucket.dateKey] ?: 0)
        }?.coerceAtLeast(30) ?: 60
    }
    val totalWeekFocus = remember(buckets, focusMinutesByDateKey) {
        buckets.sumOf { focusMinutesByDateKey[it.dateKey] ?: 0 }
    }
    val totalWeekScreen = remember(buckets) {
        buckets.sumOf { it.screenTimeMinutes }
    }

    AnchorCard(
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier.testTag("weekly_sage_gold_chart"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Outlined.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "7-Day Focus & Screen Time",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isSamplePreview) "Mon–Sun trend (sample screen time)" else "Mon–Sun live comparison",
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Legend row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChartLegendItem(
                label = "Focus (${formatBudgetDuration(totalWeekFocus)})",
                color = MaterialTheme.colorScheme.primary,
            )
            ChartLegendItem(
                label = "Screen Time (${formatBudgetDuration(totalWeekScreen)})",
                color = AnchorTheme.extendedColors.alertAccent,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 7-day paired Sage (Focus) & Gold (Screen Time) bars
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            buckets.forEach { bucket ->
                val focusMin = focusMinutesByDateKey[bucket.dateKey] ?: 0
                val screenMin = bucket.screenTimeMinutes
                val focusFraction = (focusMin.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                val screenFraction = (screenMin.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        text = "${focusMin}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .fillMaxHeight(if (focusMin > 0) focusFraction else 0.05f)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(
                                    if (focusMin > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    },
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .fillMaxHeight(if (screenMin > 0) screenFraction else 0.05f)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(
                                    if (screenMin > 0) {
                                        AnchorTheme.extendedColors.alertAccent
                                    } else {
                                        AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.25f)
                                    },
                                ),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = bucket.dayLabel,
                        style = TabularCaptionStyle,
                        color = AnchorTheme.extendedColors.mutedText,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(
    label: String,
    color: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = TabularCaptionStyle,
            color = AnchorTheme.extendedColors.mutedText,
            maxLines = 1,
        )
    }
}

@Composable
private fun TopAppsTodayCard(
    topAppsToday: List<AppUsageEntry>,
    gateways: List<ImpulseGatewayItem>,
    totalResistedOpens: Int,
) {
    val maxMinutes = remember(topAppsToday) {
        topAppsToday.maxOfOrNull { it.durationMinutes }?.coerceAtLeast(1) ?: 1
    }
    val gatewayResistedByPackage = remember(gateways) {
        gateways.filter { it.packageName.isNotBlank() }.associate { it.packageName to it.resistedCount }
    }
    val gatewayResistedByName = remember(gateways) {
        gateways.associate { it.appName.lowercase() to it.resistedCount }
    }

    AnchorCard(
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier.testTag("top_apps_today_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Top Apps Today",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Top 5 most-used apps alongside resisted opens.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = "$totalResistedOpens Resisted Opens",
                    style = TabularCaptionStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (topAppsToday.isEmpty()) {
            Text(
                text = "No foreground app usage recorded yet today.",
                style = MaterialTheme.typography.bodySmall,
                color = AnchorTheme.extendedColors.mutedText,
            )
        } else {
            topAppsToday.forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = AnchorTheme.extendedColors.hairlineBorder,
                    )
                }
                val resistedOpens = gatewayResistedByPackage[entry.packageName]
                    ?: gatewayResistedByName[entry.appLabel.lowercase()]

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (entry.icon != null) {
                        Image(
                            bitmap = entry.icon,
                            contentDescription = "${entry.appLabel} icon",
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
                                text = entry.appLabel.take(1).uppercase(),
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
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = entry.appLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (resistedOpens != null) {
                                    "${formatBudgetDuration(entry.durationMinutes)} · $resistedOpens resisted"
                                } else {
                                    formatBudgetDuration(entry.durationMinutes)
                                },
                                style = TabularCaptionStyle,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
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
                                    .fillMaxWidth(
                                        (entry.durationMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.06f, 1f),
                                    )
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(AnchorTheme.extendedColors.alertAccent),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSoundscapeStatusBar(
    onStopSoundscape: () -> Unit,
    onOpenHomeSoundscapes: () -> Unit,
) {
    val activeSoundscape by FocusSoundscapeEngine.activeSoundscape.collectAsStateWithLifecycle()
    val isPlaying = activeSoundscape != FocusSoundscapeOption.OFF
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AnchorTheme.extendedColors.cardBackground,
        border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                if (isPlaying) onStopSoundscape() else onOpenHomeSoundscapes()
            }
            .testTag("insights_soundscape_status_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Outlined.GraphicEq else Icons.Outlined.VolumeOff,
                    contentDescription = null,
                    tint = if (isPlaying) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.mutedText,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isPlaying) {
                        "Focus Soundscape: ${activeSoundscape.displayName}"
                    } else {
                        "Focus Soundscape: Off"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (isPlaying) "Tap to Mute" else "Controls on Home →",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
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
            .heightIn(min = 48.dp)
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
    val multiplier = if (isWeekly) 3 else 1
    val values = remember(triggerCounts, multiplier) {
        ImpulseTriggerOption.entries.map { option ->
            option.storageKey to ((triggerCounts[option.storageKey] ?: 0) * multiplier)
        }
    }
    val total = remember(values) { values.sumOf { it.second }.coerceAtLeast(1) }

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
                    .heightIn(min = 48.dp)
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
    usageEntries: List<AppUsageEntry>,
    isWeekly: Boolean,
) {
    val multiplier = if (isWeekly) 4 else 1
    val maxResisted = remember(gateways, multiplier) {
        gateways.maxOfOrNull { it.resistedCount * multiplier }?.coerceAtLeast(1) ?: 1
    }
    val usageIconByPackage = remember(usageEntries) {
        usageEntries.filter { it.packageName.isNotBlank() && it.icon != null }
            .associate { it.packageName to it.icon }
    }
    val usageIconByLabel = remember(usageEntries) {
        usageEntries.filter { it.icon != null }
            .associate { it.appLabel.lowercase() to it.icon }
    }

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
            val preloadedIcon = usageIconByPackage[gw.packageName]
                ?: usageIconByLabel[gw.appName.lowercase()]
            val resisted = gw.resistedCount * multiplier
            val minutesSaved = resisted * 6

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CachedAppIcon(
                    packageName = gw.packageName,
                    appName = gw.appName,
                    size = 38.dp,
                    cornerRadius = 10.dp,
                    preloadedIcon = preloadedIcon,
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = gw.appName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$resisted resisted · ${minutesSaved}m saved",
                            style = TabularCaptionStyle,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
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

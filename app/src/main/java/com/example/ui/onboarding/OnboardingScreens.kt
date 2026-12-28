package com.example.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.apps.GatewayQuickPreset
import com.example.data.apps.InstalledAppsHelper
import com.example.data.apps.LaunchableAppInfo
import com.example.data.local.AnchorUserPreferences
import com.example.service.BlockerPermissionHelper
import com.example.ui.components.AnchorCard
import com.example.ui.components.AnchorEmblem
import com.example.ui.components.AnchorPrimaryButton
import com.example.ui.components.EditorialBadge
import com.example.ui.model.ImpulseTriggerOption
import com.example.ui.model.formatBudgetDuration
import com.example.ui.overlays.AccessibilityDisclosureModal
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle
import com.example.ui.theme.TabularDisplayStyle
import kotlin.math.roundToInt

@Composable
fun OnboardingFlow(
    initialBudgetMinutes: Int = AnchorUserPreferences.DEFAULT_BUDGET_MINUTES,
    initialTrigger: String = ImpulseTriggerOption.BOREDOM.storageKey,
    onAccessibilityDisclosureAccepted: () -> Unit = {},
    onComplete: (budgetMinutes: Int, primaryTrigger: String, selectedApps: List<Pair<String, String>>) -> Unit,
) {
    val context = LocalContext.current
    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var budgetMinutes by rememberSaveable { mutableIntStateOf(initialBudgetMinutes) }
    var selectedTrigger by rememberSaveable {
        mutableStateOf(
            if (initialTrigger.isNotBlank()) initialTrigger else ImpulseTriggerOption.BOREDOM.storageKey,
        )
    }

    var availableApps by remember { mutableStateOf(InstalledAppsHelper.defaultEntries) }
    val selectedApps = remember {
        mutableStateMapOf<String, String>().apply {
            InstalledAppsHelper.defaultEntries.take(3).forEach { app ->
                put(app.packageName, app.appLabel)
            }
        }
    }

    LaunchedEffect(context) {
        val loaded = InstalledAppsHelper.loadLaunchableApps(context)
        availableApps = loaded
        if (selectedApps.isEmpty()) {
            loaded.take(3).forEach { app ->
                selectedApps[app.packageName] = app.appLabel
            }
        }
    }

    BackHandler(enabled = currentStep > 0) {
        currentStep = (currentStep - 1).coerceAtLeast(0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally(tween(280)) { it / 5 } + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(tween(240)) { -it / 6 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(280)) { -it / 5 } + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(tween(240)) { it / 6 } + fadeOut(tween(180)))
                }
            },
            label = "onboarding_step_transition",
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) { step ->
            when (step) {
                0 -> OnboardingGatewaysStep(
                    availableApps = availableApps,
                    selectedPackages = selectedApps.keys,
                    onToggleApp = { app ->
                        if (selectedApps.containsKey(app.packageName)) {
                            selectedApps.remove(app.packageName)
                        } else {
                            selectedApps[app.packageName] = app.appLabel
                        }
                    },
                    onSelectPreset = { preset ->
                        val matching = availableApps.filter { InstalledAppsHelper.matchesPreset(it, preset) }
                        if (matching.isNotEmpty()) {
                            matching.take(3).forEach { app ->
                                selectedApps[app.packageName] = app.appLabel
                            }
                        }
                    },
                    onContinue = { currentStep = 1 },
                )

                1 -> OnboardingBudgetStep(
                    budgetMinutes = budgetMinutes,
                    selectedTrigger = selectedTrigger,
                    onBudgetChange = { budgetMinutes = it },
                    onTriggerSelected = { selectedTrigger = it },
                    onBack = { currentStep = 0 },
                    onContinue = { currentStep = 2 },
                )

                else -> OnboardingPermissionsStep(
                    onBack = { currentStep = 1 },
                    onAccessibilityDisclosureAccepted = onAccessibilityDisclosureAccepted,
                    onFinish = {
                        onComplete(
                            budgetMinutes,
                            selectedTrigger,
                            selectedApps.entries.map { it.key to it.value },
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun OnboardingGatewaysStep(
    availableApps: List<LaunchableAppInfo>,
    selectedPackages: Set<String>,
    onToggleApp: (LaunchableAppInfo) -> Unit,
    onSelectPreset: (GatewayQuickPreset) -> Unit,
    onContinue: () -> Unit,
) {
    val displayedApps = remember(availableApps) { availableApps.take(12) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = 18.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "onboarding_gateways_header", contentType = "header") {
            Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnchorEmblem(size = 42.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text(
                    text = stringResource(R.string.onboarding_step_indicator_1),
                    style = TabularCaptionStyle,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            EditorialBadge(
                text = "IMPULSE GATEWAYS",
                dotColor = AnchorTheme.extendedColors.alertAccent,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Choose Apps to Pause Before Opening",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Anchor replaces autopilot scrolling with a 10-second breathing pause. Pick up to 3 core apps to guard first (you can change these anytime).",
                style = MaterialTheme.typography.bodyMedium,
                color = AnchorTheme.extendedColors.mutedText,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GatewayQuickPreset.entries.forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = AnchorTheme.extendedColors.cardBackground,
                        border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .clickable { onSelectPreset(preset) }
                            .testTag("onboarding_preset_${preset.name.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = "+ ${preset.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            }
            }

            items(
                items = displayedApps,
                key = { it.packageName },
                contentType = { "onboarding_app_row" },
            ) { app ->
                    val isSelected = app.packageName in selectedPackages
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            AnchorTheme.extendedColors.cardBackground
                        },
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.hairlineBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToggleApp(app) }
                            .testTag("onboarding_app_${app.packageName}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = "${app.appLabel} icon",
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = app.appLabel.take(1).uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AnchorTheme.extendedColors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onToggleApp(app) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.primary,
                                    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            )
                        }
                    }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 20.dp),
        ) {
            AnchorPrimaryButton(
                text = if (selectedPackages.isEmpty()) {
                    "Continue with Default Gateways"
                } else {
                    "Continue (${selectedPackages.size} selected)"
                },
                onClick = onContinue,
                testTag = "begin_reset_button",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingBudgetStep(
    budgetMinutes: Int,
    selectedTrigger: String,
    onBudgetChange: (Int) -> Unit,
    onTriggerSelected: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val haptic = LocalHapticFeedback.current
    val minMin = AnchorUserPreferences.MIN_BUDGET_MINUTES
    val maxMin = AnchorUserPreferences.MAX_BUDGET_MINUTES
    val stepSize = 15
    val totalSteps = ((maxMin - minMin) / stepSize) - 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(top = 12.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("onboarding_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.onboarding_back_cd),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.onboarding_step_indicator_2),
                    style = TabularCaptionStyle,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            EditorialBadge(
                text = stringResource(R.string.onboarding_budget_badge),
                dotColor = MaterialTheme.colorScheme.primary,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.onboarding_budget_title),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.onboarding_budget_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = AnchorTheme.extendedColors.mutedText,
            )

            Spacer(modifier = Modifier.height(22.dp))

            AnchorCard(contentPadding = PaddingValues(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_budget_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = if (budgetMinutes <= 150) "Intentional" else "Gradual Reset",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = formatBudgetDuration(budgetMinutes),
                    style = TabularDisplayStyle,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_readout_text"),
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "per day for impulse-prone apps",
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Slider(
                    value = budgetMinutes.toFloat(),
                    onValueChange = { raw ->
                        val snapped = (((raw - minMin) / stepSize).roundToInt() * stepSize + minMin)
                            .coerceIn(minMin, maxMin)
                        if (snapped != budgetMinutes) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBudgetChange(snapped)
                        }
                    },
                    valueRange = minMin.toFloat()..maxMin.toFloat(),
                    steps = totalSteps,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = AnchorTheme.extendedColors.hairlineBorder,
                        activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f),
                        inactiveTickColor = AnchorTheme.extendedColors.mutedText.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("attention_budget_slider"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("30m", style = TabularCaptionStyle, color = AnchorTheme.extendedColors.mutedText)
                    Text("2h 30m default", style = TabularCaptionStyle, color = AnchorTheme.extendedColors.mutedText)
                    Text("6h", style = TabularCaptionStyle, color = AnchorTheme.extendedColors.mutedText)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.onboarding_budget_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.onboarding_trigger_section_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.onboarding_trigger_section_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = AnchorTheme.extendedColors.mutedText,
            )

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ImpulseTriggerOption.entries.forEach { option ->
                    val isSelected = selectedTrigger == option.storageKey
                    TriggerChip(
                        label = stringResource(option.labelRes),
                        selected = isSelected,
                        onClick = { onTriggerSelected(option.storageKey) },
                        testTag = "trigger_chip_${option.name.lowercase()}",
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 20.dp),
        ) {
            AnchorPrimaryButton(
                text = "Continue to Focus Guard",
                onClick = onContinue,
                testTag = "onboarding_step2_continue",
            )
        }
    }
}

@Composable
private fun OnboardingPermissionsStep(
    onBack: () -> Unit,
    onAccessibilityDisclosureAccepted: () -> Unit,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAccessibilityEnabled by remember {
        mutableStateOf(BlockerPermissionHelper.isAccessibilityServiceEnabled(context))
    }
    var isOverlayGranted by remember {
        mutableStateOf(BlockerPermissionHelper.isOverlayPermissionGranted(context))
    }
    var showDisclosure by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = BlockerPermissionHelper.isAccessibilityServiceEnabled(context)
                isOverlayGranted = BlockerPermissionHelper.isOverlayPermissionGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("onboarding_permissions_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.onboarding_back_cd),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.onboarding_step_indicator_3),
                    style = TabularCaptionStyle,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            EditorialBadge(
                text = "FOCUS GUARD SETUP",
                dotColor = MaterialTheme.colorScheme.primary,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Enable Mindful Pause Overlays",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "To catch impulsive app opens and draw your calm breathing overlay, grant these two system permissions. You can also finish now and enable them later in Settings.",
                style = MaterialTheme.typography.bodyLarge,
                color = AnchorTheme.extendedColors.mutedText,
            )

            Spacer(modifier = Modifier.height(22.dp))

            OnboardingPermissionCard(
                icon = Icons.Outlined.Visibility,
                title = "Accessibility Service",
                body = "Detects foreground package switches into your selected distracting apps—never reads screen text, messages, or passwords.",
                granted = isAccessibilityEnabled,
                buttonLabel = if (isAccessibilityEnabled) "Enabled" else "Review Disclosure & Enable",
                onClick = {
                    if (isAccessibilityEnabled) {
                        BlockerPermissionHelper.openAccessibilitySettings(context)
                    } else {
                        showDisclosure = true
                    }
                },
                testTag = "onboarding_accessibility_button",
            )

            Spacer(modifier = Modifier.height(12.dp))

            OnboardingPermissionCard(
                icon = Icons.Outlined.Layers,
                title = "Display Over Other Apps",
                body = "Allows Anchor to display your breathing pause, Ulysses Focus Lock, and Cool-Off overlays on top of distracting apps.",
                granted = isOverlayGranted,
                buttonLabel = if (isOverlayGranted) "Granted" else "Grant Overlay Permission",
                onClick = { BlockerPermissionHelper.openOverlaySettings(context) },
                testTag = "onboarding_overlay_button",
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnchorPrimaryButton(
                text = stringResource(R.string.onboarding_enter_anchor),
                onClick = onFinish,
                testTag = "enter_anchor_button",
            )
            if (!isAccessibilityEnabled || !isOverlayGranted) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_skip_permissions"),
                ) {
                    Text(
                        text = "Skip for Now",
                        style = MaterialTheme.typography.labelLarge,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }
            }
        }
    }

    if (showDisclosure) {
        AccessibilityDisclosureModal(
            onAgreeAndOpenSettings = {
                onAccessibilityDisclosureAccepted()
                showDisclosure = false
                BlockerPermissionHelper.openAccessibilitySettings(context)
            },
            onDecline = {
                showDisclosure = false
            },
        )
    }
}

@Composable
private fun OnboardingPermissionCard(
    icon: ImageVector,
    title: String,
    body: String,
    granted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit,
    testTag: String,
) {
    AnchorCard(
        borderColor = if (granted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            AnchorTheme.extendedColors.hairlineBorder
        },
        contentPadding = PaddingValues(18.dp),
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.alertAccent,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (granted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    AnchorTheme.extendedColors.alertContainer
                },
            ) {
                Text(
                    text = if (granted) "Active" else "Needed",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        AnchorTheme.extendedColors.onAlertContainer
                    },
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = AnchorTheme.extendedColors.mutedText,
        )
        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(100.dp),
            color = if (granted) AnchorTheme.extendedColors.cardSubtle else MaterialTheme.colorScheme.primary,
            border = if (granted) BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder) else null,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(100.dp))
                .clickable(onClick = onClick)
                .testTag(testTag),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (granted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TriggerChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        AnchorTheme.extendedColors.cardBackground
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        AnchorTheme.extendedColors.hairlineBorder
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else AnchorTheme.extendedColors.hairlineBorder.copy(alpha = 0.5f),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = contentColor,
            )
        }
    }
}

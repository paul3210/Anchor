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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AnchorUserPreferences
import com.example.ui.components.AnchorCard
import com.example.ui.components.AnchorEmblem
import com.example.ui.components.AnchorPrimaryButton
import com.example.ui.components.EditorialBadge
import com.example.ui.model.ImpulseTriggerOption
import com.example.ui.model.formatBudgetDuration
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle
import com.example.ui.theme.TabularDisplayStyle
import kotlin.math.roundToInt

@Composable
fun OnboardingFlow(
    initialBudgetMinutes: Int = AnchorUserPreferences.DEFAULT_BUDGET_MINUTES,
    initialTrigger: String = ImpulseTriggerOption.BOREDOM.storageKey,
    onComplete: (budgetMinutes: Int, primaryTrigger: String) -> Unit,
) {
    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var budgetMinutes by rememberSaveable { mutableIntStateOf(initialBudgetMinutes) }
    var selectedTrigger by rememberSaveable {
        mutableStateOf(
            if (initialTrigger.isNotBlank()) initialTrigger else ImpulseTriggerOption.BOREDOM.storageKey,
        )
    }

    BackHandler(enabled = currentStep == 1) {
        currentStep = 0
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
            if (step == 0) {
                OnboardingIntroScreen(
                    onBeginReset = { currentStep = 1 },
                )
            } else {
                OnboardingCalibrationScreen(
                    budgetMinutes = budgetMinutes,
                    selectedTrigger = selectedTrigger,
                    onBudgetChange = { budgetMinutes = it },
                    onTriggerSelected = { selectedTrigger = it },
                    onBack = { currentStep = 0 },
                    onEnterAnchor = { onComplete(budgetMinutes, selectedTrigger) },
                )
            }
        }
    }
}

@Composable
private fun OnboardingIntroScreen(
    onBeginReset: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_anchor_calm_1798311613542)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(top = 18.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnchorEmblem(size = 44.dp)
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

            Spacer(modifier = Modifier.height(22.dp))

            EditorialBadge(
                text = stringResource(R.string.onboarding_badge),
                dotColor = AnchorTheme.extendedColors.alertAccent,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = AnchorTheme.extendedColors.mutedText,
            )

            Spacer(modifier = Modifier.height(20.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = AnchorTheme.extendedColors.cardBackground,
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
            ) {
                AsyncImage(
                    model = R.drawable.img_anchor_calm_1798311613542,
                    contentDescription = stringResource(R.string.hero_art_cd),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.2f)
                        .alpha(if (AnchorTheme.extendedColors.isDark) 0.78f else 1f),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            NeurosciencePillarCard(
                icon = Icons.Outlined.Air,
                title = stringResource(R.string.onboarding_pillar_1_title),
                body = stringResource(R.string.onboarding_pillar_1_body),
            )
            Spacer(modifier = Modifier.height(12.dp))
            NeurosciencePillarCard(
                icon = Icons.Outlined.LockClock,
                title = stringResource(R.string.onboarding_pillar_2_title),
                body = stringResource(R.string.onboarding_pillar_2_body),
            )
            Spacer(modifier = Modifier.height(12.dp))
            NeurosciencePillarCard(
                icon = Icons.Outlined.Psychology,
                title = stringResource(R.string.onboarding_pillar_3_title),
                body = stringResource(R.string.onboarding_pillar_3_body),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 20.dp),
        ) {
            AnchorPrimaryButton(
                text = stringResource(R.string.onboarding_begin_reset),
                onClick = onBeginReset,
                testTag = "begin_reset_button",
            )
        }
    }
}

@Composable
private fun NeurosciencePillarCard(
    icon: ImageVector,
    title: String,
    body: String,
) {
    AnchorCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                    .border(
                        BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                        RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingCalibrationScreen(
    budgetMinutes: Int,
    selectedTrigger: String,
    onBudgetChange: (Int) -> Unit,
    onTriggerSelected: (String) -> Unit,
    onBack: () -> Unit,
    onEnterAnchor: () -> Unit,
) {
    val scrollState = rememberScrollState()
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

            Spacer(modifier = Modifier.height(24.dp))

            // Daily Attention Budget Slider Card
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
                        onBudgetChange(snapped)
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
                    Text(
                        text = "30m",
                        style = TabularCaptionStyle,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                    Text(
                        text = "2h 30m default",
                        style = TabularCaptionStyle,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                    Text(
                        text = "6h",
                        style = TabularCaptionStyle,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.onboarding_budget_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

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
                text = stringResource(R.string.onboarding_enter_anchor),
                onClick = onEnterAnchor,
                testTag = "enter_anchor_button",
            )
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

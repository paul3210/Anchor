package com.example.ui.rhythms

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.apps.InstalledAppsHelper
import com.example.data.apps.LaunchableAppInfo
import com.example.data.local.AttentionRhythmItem
import com.example.data.local.PsychologyBlueprint
import com.example.ui.components.AnchorCard
import com.example.ui.components.AnchorPrimaryButton
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle
import com.example.ui.theme.TabularMetricStyle

@Composable
fun RhythmBuilderSheetContent(
    editingItem: AttentionRhythmItem?,
    onSave: (AttentionRhythmItem) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    val isEditing = editingItem != null
    var title by remember(editingItem) { mutableStateOf(editingItem?.title ?: "") }
    var startHour by remember(editingItem) { mutableIntStateOf(editingItem?.startHour ?: 9) }
    var startMinute by remember(editingItem) { mutableIntStateOf(editingItem?.startMinute ?: 0) }
    var endHour by remember(editingItem) { mutableIntStateOf(editingItem?.endHour ?: 10) }
    var endMinute by remember(editingItem) { mutableIntStateOf(editingItem?.endMinute ?: 30) }
    var selectedDays by remember(editingItem) {
        mutableStateOf(editingItem?.daysActive ?: setOf(0, 1, 2, 3, 4))
    }
    var selectedApps by remember(editingItem) {
        mutableStateOf(
            (editingItem?.blockedApps ?: listOf("YouTube", "Instagram", "TikTok")).toSet(),
        )
    }
    var frictionLevel by remember(editingItem) {
        mutableStateOf(editingItem?.frictionLevel ?: AttentionRhythmItem.FRICTION_BREATH)
    }

    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var installedApps by remember { mutableStateOf<List<LaunchableAppInfo>>(InstalledAppsHelper.defaultEntries) }
    LaunchedEffect(Unit) {
        val loaded = InstalledAppsHelper.loadLaunchableApps(context)
        val merged = linkedMapOf<String, LaunchableAppInfo>()
        loaded.forEach { merged[it.appLabel.lowercase()] = it }
        PsychologyBlueprint.ALL_APPS.forEach { fallbackName ->
            if (!merged.containsKey(fallbackName.lowercase())) {
                merged[fallbackName.lowercase()] = LaunchableAppInfo(
                    packageName = "",
                    appLabel = fallbackName,
                    icon = null,
                )
            }
        }
        installedApps = merged.values.take(18)
    }

    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
    val canSave = title.trim().isNotEmpty() && selectedDays.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 28.dp),
    ) {
        item(key = "rhythm_builder_form", contentType = "form_header") {
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isEditing) "Edit Attention Rhythm" else "Custom Attention Rhythm",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (isEditing && onDelete != null) {
                IconButton(
                    onClick = { onDelete(editingItem.id) },
                    modifier = Modifier.testTag("delete_rhythm_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete rhythm",
                        tint = AnchorTheme.extendedColors.alertAccent,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Pre-commit boundaries while your prefrontal cortex is calm.",
            style = MaterialTheme.typography.bodyMedium,
            color = AnchorTheme.extendedColors.mutedText,
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Rhythm name") },
            placeholder = { Text("e.g., Deep Writing Window") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = AnchorTheme.extendedColors.hairlineBorder,
                focusedContainerColor = AnchorTheme.extendedColors.cardBackground,
                unfocusedContainerColor = AnchorTheme.extendedColors.cardBackground,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rhythm_name_input"),
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Start & End Time Selectors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TimeSelectorCard(
                label = "Start Time",
                timeText = AttentionRhythmItem.formatClock12h(startHour, startMinute),
                onClick = { pickingStartTime = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("rhythm_start_time_button"),
            )
            TimeSelectorCard(
                label = "End Time",
                timeText = AttentionRhythmItem.formatClock12h(endHour, endMinute),
                onClick = { pickingEndTime = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("rhythm_end_time_button"),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Day-of-Week Pill Toggles
        Text(
            text = "Active Days",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            dayLabels.forEachIndexed { dayIndex, letter ->
                val active = dayIndex in selectedDays
                Surface(
                    shape = CircleShape,
                    color = if (active) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        AnchorTheme.extendedColors.cardBackground
                    },
                    border = BorderStroke(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.hairlineBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .clickable {
                            selectedDays = if (active) {
                                if (selectedDays.size > 1) selectedDays - dayIndex else selectedDays
                            } else {
                                selectedDays + dayIndex
                            }
                        }
                        .testTag("rhythm_day_$dayIndex"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Friction Level Selector
        Text(
            text = "Friction Level",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FrictionOptionCard(
                label = AttentionRhythmItem.FRICTION_BREATH,
                subtitle = "Calm mindful delay",
                icon = Icons.Outlined.Air,
                selected = frictionLevel == AttentionRhythmItem.FRICTION_BREATH,
                onClick = { frictionLevel = AttentionRhythmItem.FRICTION_BREATH },
                modifier = Modifier
                    .weight(1f)
                    .testTag("friction_breath_option"),
            )
            FrictionOptionCard(
                label = AttentionRhythmItem.FRICTION_ULYSSES,
                subtitle = "Strict break modal",
                icon = Icons.Outlined.Lock,
                selected = frictionLevel == AttentionRhythmItem.FRICTION_ULYSSES,
                onClick = { frictionLevel = AttentionRhythmItem.FRICTION_ULYSSES },
                modifier = Modifier
                    .weight(1f)
                    .testTag("friction_ulysses_option"),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Distracting Apps Multi-Select Checklist
        Text(
            text = "Distracting Apps (${selectedApps.size} selected)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        }
        }

        itemsIndexed(
            items = installedApps,
            key = { _, appInfo -> appInfo.packageName.ifBlank { "fallback_${appInfo.appLabel}" } },
            contentType = { _, _ -> "app_check_row" },
        ) { index, appInfo ->
            val appLabel = appInfo.appLabel
            val checked = appLabel in selectedApps
            val isFirst = index == 0
            val isLast = index == installedApps.lastIndex
            val cardShape = when {
                isFirst && isLast -> RoundedCornerShape(20.dp)
                isFirst -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                isLast -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                else -> RoundedCornerShape(0.dp)
            }
            Surface(
                shape = cardShape,
                color = AnchorTheme.extendedColors.cardBackground,
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                    if (!isFirst) {
                        HorizontalDivider(color = AnchorTheme.extendedColors.hairlineBorder)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable {
                                selectedApps = if (checked) selectedApps - appLabel else selectedApps + appLabel
                            }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (appInfo.icon != null) {
                                Image(
                                    bitmap = appInfo.icon,
                                    contentDescription = "${appLabel} icon",
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = appLabel.take(1).uppercase(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = appLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (appInfo.packageName.isNotBlank()) {
                                    Text(
                                        text = appInfo.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AnchorTheme.extendedColors.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (checked) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.cardSubtle,
                                )
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (checked) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.hairlineBorder,
                                    ),
                                    RoundedCornerShape(6.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (checked) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "rhythm_builder_save", contentType = "form_footer") {
        Spacer(modifier = Modifier.height(22.dp))

        AnchorPrimaryButton(
            text = if (isEditing) "Save Changes" else "Save Attention Rhythm",
            enabled = canSave,
            onClick = {
                val baseTags = editingItem?.neuroscienceTags?.takeIf { it.isNotEmpty() }
                    ?: listOf(
                        if (frictionLevel == AttentionRhythmItem.FRICTION_ULYSSES) {
                            "Ulysses Pact friction"
                        } else {
                            "Mindful dopamine reset"
                        },
                    )
                onSave(
                    AttentionRhythmItem(
                        id = editingItem?.id ?: "rhythm_${System.currentTimeMillis()}",
                        title = title.trim(),
                        startHour = startHour,
                        startMinute = startMinute,
                        endHour = endHour,
                        endMinute = endMinute,
                        daysActive = selectedDays,
                        blockedApps = selectedApps.toList(),
                        frictionLevel = frictionLevel,
                        neuroscienceTags = baseTags,
                        iconKey = editingItem?.iconKey ?: "clock",
                        isEnabled = editingItem?.isEnabled ?: true,
                        completedThisWeek = editingItem?.completedThisWeek ?: 5,
                        targetThisWeek = editingItem?.targetThisWeek ?: 6,
                    ),
                )
            },
            testTag = "save_rhythm_button",
        )
        }
    }

    if (pickingStartTime) {
        CompactTimePickerDialog(
            title = "Start Time",
            initialHour = startHour,
            initialMinute = startMinute,
            onDismiss = { pickingStartTime = false },
            onConfirm = { h, m ->
                startHour = h
                startMinute = m
                pickingStartTime = false
            },
        )
    }

    if (pickingEndTime) {
        CompactTimePickerDialog(
            title = "End Time",
            initialHour = endHour,
            initialMinute = endMinute,
            onDismiss = { pickingEndTime = false },
            onConfirm = { h, m ->
                endHour = h
                endMinute = m
                pickingEndTime = false
            },
        )
    }
}

@Composable
private fun TimeSelectorCard(
    label: String,
    timeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AnchorTheme.extendedColors.cardBackground,
        border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = timeText,
                style = TabularMetricStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun FrictionOptionCard(
    label: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (label == AttentionRhythmItem.FRICTION_ULYSSES) {
        AnchorTheme.extendedColors.alertAccent
    } else {
        MaterialTheme.colorScheme.primary
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else AnchorTheme.extendedColors.cardBackground,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) accent else AnchorTheme.extendedColors.hairlineBorder,
        ),
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else AnchorTheme.extendedColors.mutedText,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AnchorTheme.extendedColors.mutedText,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CompactTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour24: Int, minute: Int) -> Unit,
) {
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = AttentionRhythmItem.formatClock12h(hour, minute),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    TimeStepper(
                        label = "Hour",
                        value = "%02d".format(hour),
                        onMinus = { hour = (hour + 23) % 24 },
                        onPlus = { hour = (hour + 1) % 24 },
                    )
                    TimeStepper(
                        label = "Min",
                        value = "%02d".format(minute),
                        onMinus = { minute = (minute + 45) % 60 },
                        onPlus = { minute = (minute + 15) % 60 },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(hour, minute) }) {
                Text("Set Time", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AnchorTheme.extendedColors.mutedText)
            }
        },
    )
}

@Composable
private fun TimeStepper(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = TabularCaptionStyle, color = AnchorTheme.extendedColors.mutedText)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinus) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label")
            }
            Text(text = value, style = TabularMetricStyle, color = MaterialTheme.colorScheme.onSurface)
            IconButton(onClick = onPlus) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase $label")
            }
        }
    }
}

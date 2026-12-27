package com.example.ui.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsPaused
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AnchorInteractiveState
import com.example.service.DeviceManufacturerGroup
import com.example.ui.components.AnchorCard
import com.example.ui.components.AnchorPrimaryButton
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle

@Composable
fun ProfileSettingsSheetContent(
    interactive: AnchorInteractiveState,
    isAuthBusy: Boolean,
    isDarkTheme: Boolean,
    isAccessibilityEnabled: Boolean,
    isOverlayGranted: Boolean,
    hasNotificationPermission: Boolean,
    isNotificationListenerEnabled: Boolean,
    isBatteryUnrestricted: Boolean,
    detectedManufacturer: DeviceManufacturerGroup?,
    onSaveDisplayName: (String) -> Unit,
    onContinueWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onToggleTheme: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    onRequestUnrestrictedBattery: () -> Unit,
    onToggleSimulatePro: (Boolean) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(
                text = "Profile & Sanctuary Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Your local sanctuary identity, account link, and reliability controls.",
                style = MaterialTheme.typography.bodyMedium,
                color = AnchorTheme.extendedColors.mutedText,
            )
        }

        // Account & Identity Card
        ProfileAccountCard(
            interactive = interactive,
            isAuthBusy = isAuthBusy,
            onSaveDisplayName = onSaveDisplayName,
            onContinueWithGoogle = onContinueWithGoogle,
            onSignOut = onSignOut,
        )

        // Appearance card (Light / Dark)
        AnchorCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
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
                        imageVector = if (isDarkTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Dark Appearance",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isDarkTheme) "Deep Slate editorial theme" else "Warm Alabaster editorial theme",
                            style = MaterialTheme.typography.bodySmall,
                            color = AnchorTheme.extendedColors.mutedText,
                        )
                    }
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = { onToggleTheme() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("settings_theme_switch"),
                )
            }
        }

        // Keep Anchor Reliable diagnostic card
        KeepAnchorReliableCard(
            isBatteryUnrestricted = isBatteryUnrestricted,
            detectedManufacturer = detectedManufacturer,
            onRequestUnrestrictedBattery = onRequestUnrestrictedBattery,
        )

        // Focus Guard Permissions card
        AnchorCard(contentPadding = PaddingValues(16.dp)) {
            Text(
                text = "Focus Guard Permissions",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))

            SettingsPermissionRow(
                icon = Icons.Outlined.Visibility,
                title = "Accessibility Service",
                subtitle = if (isAccessibilityEnabled) {
                    "Active — detects selected app opens only"
                } else {
                    "Tap to review Prominent Disclosure & enable"
                },
                granted = isAccessibilityEnabled,
                onClick = onRequestAccessibility,
                testTag = "settings_accessibility_row",
            )
            HorizontalDivider(
                color = AnchorTheme.extendedColors.hairlineBorder,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            SettingsPermissionRow(
                icon = Icons.Outlined.Layers,
                title = "Display Over Other Apps",
                subtitle = if (isOverlayGranted) {
                    "Granted — full-screen pause overlays enabled"
                } else {
                    "Required for breathing pause & focus lock"
                },
                granted = isOverlayGranted,
                onClick = onOpenOverlaySettings,
                testTag = "settings_overlay_row",
            )
            HorizontalDivider(
                color = AnchorTheme.extendedColors.hairlineBorder,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            SettingsPermissionRow(
                icon = Icons.Outlined.NotificationsActive,
                title = "Focus Alerts & Reminders",
                subtitle = "Delivers 1-minute pass warnings & check-ins",
                granted = hasNotificationPermission,
                ungrantedLabel = "Allow",
                onClick = onRequestNotifications,
                testTag = "settings_notifications_row",
            )
            HorizontalDivider(
                color = AnchorTheme.extendedColors.hairlineBorder,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            SettingsPermissionRow(
                icon = Icons.Outlined.NotificationsPaused,
                title = "Distraction Notification Silencer",
                subtitle = "Holds social alerts until your focus block ends",
                granted = isNotificationListenerEnabled,
                ungrantedLabel = "Enable",
                onClick = onOpenNotificationListenerSettings,
                testTag = "settings_notification_listener_row",
            )
        }

        // Discreet Preview Pro Toggle moved here from the Paywall sheet
        AnchorCard(
            containerColor = AnchorTheme.extendedColors.cardSubtle,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Preview: Toggle Pro Status",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (interactive.isProUnlocked) {
                            "Pro active (preview mode)"
                        } else {
                            "Free tier active (3-app cap & voluntary ads)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }
                Switch(
                    checked = interactive.isProUnlocked,
                    onCheckedChange = onToggleSimulatePro,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("profile_preview_pro_switch"),
                )
            }
        }
    }
}

@Composable
private fun ProfileAccountCard(
    interactive: AnchorInteractiveState,
    isAuthBusy: Boolean,
    onSaveDisplayName: (String) -> Unit,
    onContinueWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
) {
    var draftName by remember(interactive.displayName) { mutableStateOf(interactive.displayName) }
    val nameDirty = draftName.trim().isNotEmpty() && draftName.trim() != interactive.displayName

    AnchorCard(
        borderColor = if (interactive.isGoogleLinked) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            AnchorTheme.extendedColors.hairlineBorder
        },
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = interactive.displayName.trim().take(1).uppercase().ifBlank { "A" },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = interactive.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Focus Title · ${interactive.consistencyTier.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (interactive.isGoogleLinked) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    AnchorTheme.extendedColors.cardSubtle
                },
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
            ) {
                Text(
                    text = if (interactive.isGoogleLinked) "Linked" else "Local",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (interactive.isGoogleLinked) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        AnchorTheme.extendedColors.mutedText
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Editable Display Name field
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draftName,
                onValueChange = { if (it.length <= 36) draftName = it },
                label = { Text("Display Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = AnchorTheme.extendedColors.hairlineBorder,
                    focusedContainerColor = AnchorTheme.extendedColors.cardSubtle,
                    unfocusedContainerColor = AnchorTheme.extendedColors.cardSubtle,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_display_name_input"),
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (nameDirty) {
                    MaterialTheme.colorScheme.primary
                } else {
                    AnchorTheme.extendedColors.cardSubtle
                },
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                modifier = Modifier
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = nameDirty) { onSaveDisplayName(draftName) }
                    .testTag("save_display_name_button"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Save display name",
                        tint = if (nameDirty) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            AnchorTheme.extendedColors.mutedText
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Account Status panel
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AnchorTheme.extendedColors.cardSubtle,
            border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = if (interactive.isGoogleLinked) {
                        "Google Account Linked"
                    } else {
                        "Guest Focus Account (Local)"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("account_status_label"),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (interactive.isGoogleLinked) {
                        "${interactive.linkedGoogleName} · ${interactive.linkedGoogleEmail}"
                    } else {
                        "ID ${interactive.guestFocusId} · No login wall required. Link Google to preserve progress across devices."
                    },
                    style = if (interactive.isGoogleLinked) {
                        MaterialTheme.typography.bodySmall
                    } else {
                        TabularCaptionStyle
                    },
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!interactive.isGoogleLinked) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .clickable(enabled = !isAuthBusy, onClick = onContinueWithGoogle)
                    .testTag("continue_with_google_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    if (isAuthBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Linking account...",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Continue with Google",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Simulated Google link — preserves your streak, Clarity XP, gateways, and Pro status.",
                style = MaterialTheme.typography.bodySmall,
                color = AnchorTheme.extendedColors.mutedText,
            )
        } else {
            OutlinedButton(
                onClick = onSignOut,
                enabled = !isAuthBusy,
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isAuthBusy) "Signing out..." else "Sign Out",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun KeepAnchorReliableCard(
    isBatteryUnrestricted: Boolean,
    detectedManufacturer: DeviceManufacturerGroup?,
    onRequestUnrestrictedBattery: () -> Unit,
) {
    var expandedManufacturer by remember(detectedManufacturer) {
        mutableStateOf(detectedManufacturer)
    }

    AnchorCard(
        borderColor = if (isBatteryUnrestricted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        } else {
            AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.6f)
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
                    imageVector = Icons.Outlined.BatteryChargingFull,
                    contentDescription = null,
                    tint = if (isBatteryUnrestricted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        AnchorTheme.extendedColors.alertAccent
                    },
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Keep Anchor Reliable",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (isBatteryUnrestricted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    AnchorTheme.extendedColors.alertContainer
                },
                modifier = Modifier.testTag("battery_status_badge"),
            ) {
                Text(
                    text = if (isBatteryUnrestricted) "Unrestricted" else "Optimization Active",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isBatteryUnrestricted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        AnchorTheme.extendedColors.onAlertContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isBatteryUnrestricted) {
                "Anchor can keep your focus timers and distraction boundaries running reliably in the background."
            } else {
                "Battery optimization may pause your Ulysses Pact timer or delay breathing pauses when your screen locks."
            },
            style = MaterialTheme.typography.bodySmall,
            color = AnchorTheme.extendedColors.mutedText,
        )

        if (!isBatteryUnrestricted) {
            Spacer(modifier = Modifier.height(14.dp))
            AnchorPrimaryButton(
                text = "Set Battery to Unrestricted",
                onClick = onRequestUnrestrictedBattery,
                testTag = "set_battery_unrestricted_button",
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = AnchorTheme.extendedColors.hairlineBorder)
        Spacer(modifier = Modifier.height(10.dp))

        val deviceName = Build.MANUFACTURER?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() } ?: "Android"
        Text(
            text = "Device Setup Steps ($deviceName)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = AnchorTheme.extendedColors.mutedText,
        )
        Spacer(modifier = Modifier.height(8.dp))

        DeviceManufacturerGroup.entries.forEach { group ->
            val isDetected = detectedManufacturer == group
            val isExpanded = expandedManufacturer == group
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDetected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    AnchorTheme.extendedColors.cardSubtle
                },
                border = BorderStroke(
                    1.dp,
                    if (isDetected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    } else {
                        AnchorTheme.extendedColors.hairlineBorder
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        expandedManufacturer = if (isExpanded) null else group
                    }
                    .testTag("oem_guide_${group.name.lowercase()}"),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 32.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        ) {
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isDetected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Text(
                                        text = "This device",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse ${group.title}" else "Expand ${group.title}",
                            tint = AnchorTheme.extendedColors.mutedText,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Text(
                            text = group.steps,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit,
    testTag: String,
    ungrantedLabel: String = "Setup",
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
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
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(100.dp),
            color = if (granted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                AnchorTheme.extendedColors.alertContainer
            },
            modifier = if (granted) {
                Modifier
            } else {
                Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(100.dp))
                    .clickable(onClick = onClick)
            },
        ) {
            Text(
                text = if (granted) "On" else ungrantedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    AnchorTheme.extendedColors.onAlertContainer
                },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

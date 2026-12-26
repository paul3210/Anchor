package com.example.ui.overlays

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.AnchorCard
import com.example.ui.components.AnchorEmblem
import com.example.ui.components.AnchorPrimaryButton
import com.example.ui.components.EditorialBadge
import com.example.ui.theme.AnchorTheme

/**
 * Standalone, dedicated Google Play Prominent Disclosure modal displayed BEFORE
 * opening Android Accessibility Settings. Never bundled with other permissions.
 */
@Composable
fun AccessibilityDisclosureModal(
    onAgreeAndEnable: () -> Unit,
    onNotNow: () -> Unit,
) {
    Dialog(
        onDismissRequest = onNotNow,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnchorEmblem(size = 54.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                    EditorialBadge(
                        text = "PROMINENT DISCLOSURE",
                        dotColor = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Accessibility Service Access",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Before you continue to Android Settings, please review how Anchor uses this permission.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AnchorTheme.extendedColors.mutedText,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AnchorCard(
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(20.dp),
                    ) {
                        Text(
                            text = "Anchor uses Android's Accessibility Service API solely to detect when a selected distracting app opens on your screen so it can display your 6-second breathing pause or Ulysses focus lock. Anchor never reads screen text, messages, passwords, or personal content, and never collects or shares data off your device.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    AnchorCard(contentPadding = PaddingValues(16.dp)) {
                        DisclosureBulletRow(
                            icon = Icons.Outlined.Shield,
                            text = "App-open detection only (no window content retrieval)",
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        DisclosureBulletRow(
                            icon = Icons.Outlined.VisibilityOff,
                            text = "Zero reading of text, messages, passwords, or taps",
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        DisclosureBulletRow(
                            icon = Icons.Outlined.Lock,
                            text = "100% on-device processing — nothing leaves your phone",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AnchorPrimaryButton(
                        text = "Agree & Enable",
                        onClick = onAgreeAndEnable,
                        testTag = "disclosure_agree_enable_button",
                    )
                    OutlinedButton(
                        onClick = onNotNow,
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("disclosure_not_now_button"),
                    ) {
                        Text(
                            text = "Not Now",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DisclosureBulletRow(
    icon: ImageVector,
    text: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

package com.example.ui.circle

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.FocusSoundscapeEngine
import com.example.audio.FocusSoundscapeOption
import com.example.audio.SoundscapeEngine
import com.example.data.local.AnchorInteractiveState
import com.example.data.local.ConsistencyTier
import com.example.ui.AnchorTimerState
import com.example.ui.components.AnchorCard
import com.example.ui.components.AnchorPrimaryButton
import com.example.ui.components.EditorialBadge
import com.example.ui.home.AnchorProPaywallSheetContent
import com.example.ui.model.formatTimerMmSs
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.TabularCaptionStyle
import com.example.ui.theme.TabularDisplayStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CircleScreen(
    interactive: AnchorInteractiveState,
    timerState: AnchorTimerState,
    soundscapeEngine: SoundscapeEngine,
    onJoinRoomFocus: (Int) -> Unit,
    onRoomSessionComplete: (String) -> Unit,
    onSetProUnlocked: (Boolean) -> Unit,
    onPartnerInviteSent: () -> Unit,
    onPairPartnerCode: (String) -> Result<String>,
    onUnpairPartner: () -> Unit,
    onShowBanner: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeRoom by remember { mutableStateOf<SilentFocusRoom?>(null) }
    var showPaywallSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "circle_header", contentType = "header") {
                Column {
                    UtcEditorialBadge()
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Accountability Circle",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Quiet co-regulation and UTC-synced focus blocks—no noisy feeds.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }
            }

            item(key = "circle_consistency_tier", contentType = "tier_card") {
                ConsistencyTierCard(
                    currentTier = interactive.consistencyTier,
                    nextTier = interactive.nextConsistencyTier,
                    progress = interactive.consistencyProgress,
                    score = interactive.consistencyScore,
                    streakDays = interactive.focusIntegrityStreak,
                    clarityXp = interactive.clarityXp,
                )
            }

            item(key = "circle_rooms_header", contentType = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Silent Body-Doubling Rooms",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    UtcRemainingText()
                }
            }

            items(
                items = SilentFocusRoom.curatedRooms,
                key = { it.id },
                contentType = { "silent_room_card" },
            ) { room ->
                SilentFocusRoomCard(
                    room = room,
                    onJoin = {
                        soundscapeEngine.stop()
                        val remainingSecs = UtcRoomClock.remainingSecondsInCurrentSlot()
                        val remainingMins = ((remainingSecs + 59) / 60).coerceAtLeast(1)
                        onJoinRoomFocus(remainingMins)
                        FocusSoundscapeEngine.play(room.defaultSoundscape)
                        activeRoom = room
                    },
                )
            }

            item(key = "circle_accountability_pact", contentType = "pact_card") {
                PersonalAccountabilityPactCard(
                    guestFocusId = interactive.guestFocusId,
                    displayName = interactive.displayName,
                    isProUnlocked = interactive.isProUnlocked,
                    inviteCount = interactive.partnerInviteCount,
                    pairedPartnerCode = interactive.pairedPartnerCode,
                    onSharePartnerInvite = {
                        sharePartnerInvite(
                            context = context,
                            displayName = interactive.displayName,
                            guestFocusId = interactive.guestFocusId,
                        )
                        onPartnerInviteSent()
                        onShowBanner("1-on-1 Accountability Pact invite ready to share")
                    },
                    onPairPartnerCode = { code ->
                        onPairPartnerCode(code).also { result ->
                            result.onSuccess { paired ->
                                onShowBanner("Paired locally with partner $paired")
                            }
                        }
                    },
                    onUnpairPartner = {
                        onUnpairPartner()
                        onShowBanner("Accountability partner unpaired")
                    },
                    onCreatePrivateCircle = {
                        if (interactive.isProUnlocked) {
                            sharePrivateCircleInvite(
                                context = context,
                                displayName = interactive.displayName,
                                guestFocusId = interactive.guestFocusId,
                            )
                            onShowBanner("Private multi-member circle invite opened")
                        } else {
                            showPaywallSheet = true
                        }
                    },
                )
            }

            item(key = "circle_bottom_spacer", contentType = "spacer") {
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

    activeRoom?.let { room ->
        val activeSoundscape by FocusSoundscapeEngine.activeSoundscape.collectAsStateWithLifecycle()
        SilentRoomOverlayModal(
            room = room,
            userDisplayName = interactive.displayName,
            activeSoundscape = activeSoundscape,
            onToggleAudio = {
                if (activeSoundscape == FocusSoundscapeOption.OFF) {
                    soundscapeEngine.stop()
                    FocusSoundscapeEngine.play(room.defaultSoundscape)
                } else {
                    FocusSoundscapeEngine.stop()
                }
            },
            onRoomSessionComplete = {
                onRoomSessionComplete(room.title)
            },
            onKudosSent = {
                onShowBanner("Quiet kudos sent to the room")
            },
            onLeave = { activeRoom = null },
        )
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
private fun ConsistencyTierCard(
    currentTier: ConsistencyTier,
    nextTier: ConsistencyTier?,
    progress: Float,
    score: Int,
    streakDays: Int,
    clarityXp: Int,
) {
    val animatedProgressState = animateFloatAsState(
        targetValue = progress.coerceIn(0.04f, 1f),
        animationSpec = tween(450),
        label = "tier_progress",
    )

    AnchorCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CONSISTENCY TIER",
                    style = MaterialTheme.typography.labelSmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentTier.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("consistency_tier_title"),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentTier.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Spa,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "$score pts",
                        style = TabularCaptionStyle.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "${streakDays}d streak \u2022 $clarityXp Clarity XP",
            style = TabularCaptionStyle,
            color = AnchorTheme.extendedColors.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(AnchorTheme.extendedColors.hairlineBorder.copy(alpha = 0.7f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .graphicsLayer {
                        scaleX = animatedProgressState.value
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .clip(RoundedCornerShape(100.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (nextTier != null) {
                "${(nextTier.minScore - score).coerceAtLeast(0)} pts to ${nextTier.title}"
            } else {
                "Highest tier reached"
            },
            style = TabularCaptionStyle,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = AnchorTheme.extendedColors.hairlineBorder)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ConsistencyTier.entries.forEach { tier ->
                val active = tier == currentTier
                val reached = score >= tier.minScore
                Text(
                    text = tier.title.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = when {
                        active -> MaterialTheme.colorScheme.primary
                        reached -> MaterialTheme.colorScheme.onSurface
                        else -> AnchorTheme.extendedColors.mutedText.copy(alpha = 0.65f)
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun rememberUtcNowMs(): Long {
    val nowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(1_000L)
            value = System.currentTimeMillis()
        }
    }
    return nowMs
}

@Composable
private fun UtcEditorialBadge() {
    val utcNowMs = rememberUtcNowMs()
    EditorialBadge(
        text = "SHARED PRESENCE · ${UtcRoomClock.formatCurrentUtcWindow(utcNowMs)}",
        dotColor = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun UtcRemainingText() {
    val utcNowMs = rememberUtcNowMs()
    Text(
        text = "${formatTimerMmSs(UtcRoomClock.remainingSecondsInCurrentSlot(utcNowMs))} left",
        style = TabularCaptionStyle.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun UtcRoomCountdownLabel(soundscapeDisplayName: String) {
    val utcNowMs = rememberUtcNowMs()
    val utcRemainingSeconds = UtcRoomClock.remainingSecondsInCurrentSlot(utcNowMs)
    val utcWindowLabel = UtcRoomClock.formatCurrentUtcWindow(utcNowMs)
    Text(
        text = "${formatTimerMmSs(utcRemainingSeconds)} left ($utcWindowLabel) • $soundscapeDisplayName",
        style = TabularCaptionStyle,
        color = AnchorTheme.extendedColors.mutedText,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun SilentFocusRoomCard(
    room: SilentFocusRoom,
    onJoin: () -> Unit,
) {
    AnchorCard(contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = AnchorTheme.extendedColors.alertContainer,
                    border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
                ) {
                    Text(
                        text = room.categoryTag,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = AnchorTheme.extendedColors.onAlertContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = room.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AnchorTheme.extendedColors.mutedText,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${room.activeCount} live",
                        style = TabularCaptionStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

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
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = null,
                    tint = AnchorTheme.extendedColors.mutedText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                UtcRoomCountdownLabel(soundscapeDisplayName = room.defaultSoundscape.displayName)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AnchorPrimaryButton(
            text = "Join Silent Room",
            onClick = onJoin,
            testTag = "join_${room.id}_button",
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SilentRoomOverlayModal(
    room: SilentFocusRoom,
    userDisplayName: String,
    activeSoundscape: FocusSoundscapeOption,
    onToggleAudio: () -> Unit,
    onRoomSessionComplete: () -> Unit,
    onKudosSent: () -> Unit,
    onLeave: () -> Unit,
) {
    BackHandler { onLeave() }

    val joinedSlotIndex = remember(room.id) { UtcRoomClock.currentSlotIndexUtc() }
    var remainingSeconds by remember(room.id) {
        mutableIntStateOf(UtcRoomClock.remainingSecondsInCurrentSlot())
    }
    var utcWindowLabel by remember(room.id) {
        mutableStateOf(UtcRoomClock.formatCurrentUtcWindow())
    }
    var isSessionComplete by remember(room.id) { mutableStateOf(false) }
    var hasAwardedCompletion by remember(room.id) { mutableStateOf(false) }
    var kudosSent by remember(room.id) { mutableStateOf(false) }

    var selectedIntention by remember { mutableStateOf("Writing") }
    var isCustomIntentionMode by remember { mutableStateOf(false) }
    var customIntentionText by remember { mutableStateOf("") }

    LaunchedEffect(room.id, joinedSlotIndex) {
        while (!isSessionComplete) {
            val nowMs = System.currentTimeMillis()
            val currentSlot = UtcRoomClock.currentSlotIndexUtc(nowMs)
            if (currentSlot > joinedSlotIndex) {
                remainingSeconds = 0
                isSessionComplete = true
                if (!hasAwardedCompletion) {
                    hasAwardedCompletion = true
                    onRoomSessionComplete()
                }
                break
            } else {
                remainingSeconds = UtcRoomClock.remainingSecondsInCurrentSlot(nowMs)
                utcWindowLabel = UtcRoomClock.formatCurrentUtcWindow(nowMs)
            }
            delay(500L)
        }
    }

    val resolvedIntention = if (isCustomIntentionMode && customIntentionText.isNotBlank()) {
        customIntentionText.trim()
    } else if (isCustomIntentionMode) {
        "Custom focus"
    } else {
        selectedIntention
    }

    val totalSeconds = UtcRoomClock.HALF_HOUR_SECONDS
    val progress = ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val trackColor = AnchorTheme.extendedColors.hairlineBorder
    val arcColor = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onLeave,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EditorialBadge(
                        text = "${room.activeCount + 1} FOCUSING SILENTLY · ${room.categoryTag.uppercase()}",
                        dotColor = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Synced to $utcWindowLabel • Cameras and chat stay off.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AnchorTheme.extendedColors.mutedText,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                if (isSessionComplete) {
                    AnchorCard(
                        contentPadding = PaddingValues(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("room_session_complete_card"),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Session Complete · +25 Clarity XP",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Everyone in this room finished the $utcWindowLabel block together.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AnchorTheme.extendedColors.mutedText,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    if (!kudosSent) {
                                        kudosSent = true
                                        onKudosSent()
                                    }
                                },
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (kudosSent) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    contentColor = if (kudosSent) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("send_quiet_kudos_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FavoriteBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (kudosSent) "Quiet Kudos sent \u2713" else "Send Quiet Kudos",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                } else {
                    // Synchronized UTC countdown ring
                    Box(
                        modifier = Modifier.size(186.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 7.dp.toPx()
                            val inset = stroke / 2f
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(stroke, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = arcColor,
                                startAngle = -90f,
                                sweepAngle = progress * 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(stroke, cap = StrokeCap.Round),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatTimerMmSs(remainingSeconds),
                                style = TabularDisplayStyle,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("silent_room_timer"),
                            )
                            Text(
                                text = "UTC synced block",
                                style = MaterialTheme.typography.bodySmall,
                                color = AnchorTheme.extendedColors.mutedText,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (activeSoundscape != FocusSoundscapeOption.OFF) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        AnchorTheme.extendedColors.cardSubtle
                    },
                    border = BorderStroke(
                        1.dp,
                        if (activeSoundscape != FocusSoundscapeOption.OFF) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        } else {
                            AnchorTheme.extendedColors.hairlineBorder
                        },
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(onClick = onToggleAudio)
                        .testTag("silent_room_soundscape_toggle"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = if (activeSoundscape != FocusSoundscapeOption.OFF) {
                                "Ambient Audio: ${activeSoundscape.displayName} • Tap to mute"
                            } else {
                                "Ambient Audio Muted • Tap to play ${room.defaultSoundscape.displayName}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (activeSoundscape != FocusSoundscapeOption.OFF) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                AnchorTheme.extendedColors.mutedText
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Your intention selector + "+ Custom" option
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Your quiet intention",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SilentFocusRoom.intentionSuggestions.forEach { intent ->
                            val selected = !isCustomIntentionMode && selectedIntention == intent
                            IntentionPill(
                                label = intent,
                                selected = selected,
                                onClick = {
                                    isCustomIntentionMode = false
                                    selectedIntention = intent
                                },
                            )
                        }
                        IntentionPill(
                            label = "+ Custom",
                            selected = isCustomIntentionMode,
                            onClick = { isCustomIntentionMode = true },
                            testTag = "custom_intention_chip",
                        )
                    }

                    if (isCustomIntentionMode) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = customIntentionText,
                            onValueChange = { if (it.length <= 36) customIntentionText = it },
                            placeholder = { Text("What are you focusing on?") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_intention_input"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Anonymous participant badges
                AnchorCard(contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Present Right Now",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val allParticipants = remember(room.id, resolvedIntention, userDisplayName) {
                        listOf(
                            FocusRoomParticipant(
                                badge = userDisplayName.take(1).uppercase().ifBlank { "Y" },
                                intention = "$resolvedIntention (You)",
                                isCurrentUser = true,
                            ),
                        ) + room.participants
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        allParticipants.forEach { participant ->
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = if (participant.isCurrentUser) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    AnchorTheme.extendedColors.cardSubtle
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (participant.isCurrentUser) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    } else {
                                        AnchorTheme.extendedColors.hairlineBorder
                                    },
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (participant.isCurrentUser) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    AnchorTheme.extendedColors.hairlineBorder
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = participant.badge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (participant.isCurrentUser) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = participant.intention,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                OutlinedButton(
                    onClick = onLeave,
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(1.dp, AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("leave_silent_room_button"),
                ) {
                    Text(
                        text = if (isSessionComplete) "Done" else "Leave Room",
                        style = MaterialTheme.typography.labelLarge,
                        color = AnchorTheme.extendedColors.alertAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun IntentionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val baseModifier = Modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(100.dp))
        .clickable(onClick = onClick)
    val finalModifier = if (testTag != null) baseModifier.testTag(testTag) else baseModifier
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            AnchorTheme.extendedColors.cardBackground
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else AnchorTheme.extendedColors.hairlineBorder,
        ),
        modifier = finalModifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun PersonalAccountabilityPactCard(
    guestFocusId: String,
    displayName: String,
    isProUnlocked: Boolean,
    inviteCount: Int,
    pairedPartnerCode: String,
    onSharePartnerInvite: () -> Unit,
    onPairPartnerCode: (String) -> Result<String>,
    onUnpairPartner: () -> Unit,
    onCreatePrivateCircle: () -> Unit,
) {
    var partnerCodeInput by remember { mutableStateOf("") }
    var pairingError by remember { mutableStateOf<String?>(null) }

    AnchorCard(contentPadding = PaddingValues(18.dp)) {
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
                    imageVector = Icons.Outlined.PersonAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Personal Accountability Pact",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Exchange an 8-character Pact Code with a trusted partner. No feeds—just mutual commitment to your daily boundaries.",
            style = MaterialTheme.typography.bodySmall,
            color = AnchorTheme.extendedColors.mutedText,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AnchorTheme.extendedColors.cardSubtle,
            border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your Pact Code ($displayName)",
                        style = MaterialTheme.typography.labelSmall,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                    Text(
                        text = guestFocusId,
                        style = TabularCaptionStyle.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (inviteCount > 0) {
                    Text(
                        text = "$inviteCount shared",
                        style = TabularCaptionStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(100.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .clip(RoundedCornerShape(100.dp))
                .clickable(onClick = onSharePartnerInvite)
                .testTag("share_pact_invite_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Share 1-on-1 Pact Code",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Offline partner pairing via 8-character Pact Code (ANC-XXXX)
        if (pairedPartnerCode.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("paired_partner_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Paired Accountability Partner",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = pairedPartnerCode,
                            style = TabularCaptionStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    TextButton(
                        onClick = onUnpairPartner,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = "Unpair",
                            style = MaterialTheme.typography.labelMedium,
                            color = AnchorTheme.extendedColors.alertAccent,
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Pair with a friend's Pact Code",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = partnerCodeInput,
                        onValueChange = { raw ->
                            partnerCodeInput = raw.uppercase().take(8)
                            pairingError = null
                        },
                        placeholder = { Text("ANC-4829") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("partner_code_input"),
                    )
                    Button(
                        onClick = {
                            onPairPartnerCode(partnerCodeInput)
                                .onSuccess {
                                    partnerCodeInput = ""
                                    pairingError = null
                                }
                                .onFailure { err ->
                                    pairingError = err.message
                                }
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("pair_partner_button"),
                    ) {
                        Text(
                            text = "Pair",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                if (pairingError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = pairingError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = AnchorTheme.extendedColors.alertAccent,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = AnchorTheme.extendedColors.hairlineBorder)
        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = AnchorTheme.extendedColors.cardSubtle,
            border = BorderStroke(
                1.dp,
                if (isProUnlocked) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    AnchorTheme.extendedColors.alertAccent.copy(alpha = 0.5f)
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onCreatePrivateCircle)
                .testTag("create_private_circle_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (isProUnlocked) Icons.Outlined.Groups else Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (isProUnlocked) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            AnchorTheme.extendedColors.alertAccent
                        },
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Multi-Member Private Circle",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isProUnlocked) {
                                "Invite up to 8 trusted focus partners"
                            } else {
                                "Create private circles beyond 1-on-1 pacts"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AnchorTheme.extendedColors.mutedText,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (isProUnlocked) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        AnchorTheme.extendedColors.alertContainer
                    },
                ) {
                    Text(
                        text = if (isProUnlocked) "Share" else "Anchor Pro",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isProUnlocked) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            AnchorTheme.extendedColors.onAlertContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

private fun sharePartnerInvite(context: Context, displayName: String, guestFocusId: String) {
    val shareText = "Join my 1-on-1 Accountability Pact in Anchor ($displayName). Open the Circle tab and enter my Pact Code to pair locally: $guestFocusId"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Anchor Accountability Pact Code: $guestFocusId")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share Accountability Pact Code"))
    }
}

private fun sharePrivateCircleInvite(context: Context, displayName: String, guestFocusId: String) {
    val shareText = "Join me in Anchor's UTC-synced Silent Focus Rooms ($displayName). Enter Pact Code $guestFocusId in the Circle tab to stay accountable together."
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Anchor Silent Focus Circle Invite")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Invite to Focus Circle"))
    }
}

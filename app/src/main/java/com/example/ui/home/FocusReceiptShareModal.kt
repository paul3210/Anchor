package com.example.ui.home

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.components.AnchorPrimaryButton
import com.example.ui.theme.AnchorTheme
import com.example.ui.theme.CleanSansFamily
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.HairlineLight
import com.example.ui.theme.MutedCharcoal
import com.example.ui.theme.OnSageContainerLight
import com.example.ui.theme.SageContainerLight
import com.example.ui.theme.SageEucalyptus
import com.example.ui.theme.SandstoneElevated
import com.example.ui.theme.TabularMonoFamily
import com.example.ui.theme.WarmAlabaster
import com.example.ui.theme.WarmTerracotta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Immutable
data class FocusReceiptData(
    val consistencyTier: String,
    val streakDays: Int,
    val clarityXp: Int,
    val minutesReclaimed: Int,
    val displayName: String,
    val completedSessionMinutes: Int? = null,
)

@Composable
fun FocusReceiptShareDialog(
    data: FocusReceiptData,
    onDismiss: () -> Unit,
    onShareError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSharing by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("focus_receipt_preview_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EditorialFocusReceiptCard(data = data)

                Spacer(modifier = Modifier.height(16.dp))

                AnchorPrimaryButton(
                    text = if (isSharing) "Preparing Receipt..." else "Share Card",
                    enabled = !isSharing,
                    onClick = {
                        isSharing = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                exportFocusReceiptToCache(context, data)
                            }
                            isSharing = false
                            result.onSuccess { uri ->
                                launchReceiptShareSheet(context, uri, data)
                                onDismiss()
                            }.onFailure {
                                onShareError("Unable to export Focus Receipt right now")
                            }
                        }
                    },
                    testTag = "share_card_confirm_button",
                )

                Spacer(modifier = Modifier.height(4.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("share_card_close_button"),
                ) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        color = AnchorTheme.extendedColors.mutedText,
                    )
                }
            }
        }
    }
}

@Composable
fun EditorialFocusReceiptCard(
    data: FocusReceiptData,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = WarmAlabaster,
        border = BorderStroke(1.5.dp, SageEucalyptus),
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("editorial_focus_receipt_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReceiptAnchorEmblem()

                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = SageContainerLight,
                    border = BorderStroke(1.dp, SageEucalyptus.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = data.consistencyTier,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = CleanSansFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = OnSageContainerLight,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "MINDFUL FOCUS LEDGER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = CleanSansFamily,
                    letterSpacing = 1.4.sp,
                ),
                color = SageEucalyptus,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Anchor Focus Receipt",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 25.sp,
                    lineHeight = 31.sp,
                ),
                color = DeepCharcoal,
            )

            if (data.completedSessionMinutes != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Completed ${data.completedSessionMinutes}-minute intentional focus block",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = CleanSansFamily),
                    color = MutedCharcoal,
                )
            }

            HorizontalDivider(
                color = HairlineLight,
                modifier = Modifier.padding(vertical = 14.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ReceiptStatTile(
                    label = "CONSISTENCY TIER",
                    value = data.consistencyTier,
                    valueIsSerif = true,
                    modifier = Modifier.weight(1f),
                )
                ReceiptStatTile(
                    label = "FOCUS INTEGRITY",
                    value = "${data.streakDays}d streak",
                    valueIsSerif = false,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ReceiptStatTile(
                    label = "CLARITY XP",
                    value = "${data.clarityXp} XP",
                    valueIsSerif = false,
                    modifier = Modifier.weight(1f),
                )
                ReceiptStatTile(
                    label = "RECLAIMED FOCUS",
                    value = "${data.minutesReclaimed} min",
                    valueIsSerif = false,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalDivider(color = HairlineLight)

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = data.displayName.ifBlank { "Focused Mind" },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = CleanSansFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = DeepCharcoal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        tint = SageEucalyptus,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Held space before impulse",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = EditorialSerifFamily,
                        ),
                        color = MutedCharcoal,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiptStatTile(
    label: String,
    value: String,
    valueIsSerif: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SandstoneElevated,
        border = BorderStroke(1.dp, HairlineLight),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = CleanSansFamily,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.0.sp,
                ),
                color = MutedCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = if (valueIsSerif) {
                    MaterialTheme.typography.titleMedium.copy(
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                    )
                } else {
                    MaterialTheme.typography.titleMedium.copy(
                        fontFamily = TabularMonoFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 17.sp,
                        fontFeatureSettings = "tnum",
                    )
                },
                color = SageEucalyptus,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ReceiptAnchorEmblem() {
    val description = stringResource(R.string.emblem_cd)
    Box(
        modifier = Modifier
            .size(44.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(SageContainerLight.copy(alpha = 0.72f))
                .border(BorderStroke(1.dp, HairlineLight), CircleShape),
        )
        ComposeCanvas(modifier = Modifier.size(25.dp)) {
            val w = size.width
            val h = size.height
            val strokeWidth = w * 0.085f
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

            val ringRadius = w * 0.14f
            val ringCenter = Offset(w * 0.5f, h * 0.16f)
            drawCircle(
                color = SageEucalyptus,
                radius = ringRadius,
                center = ringCenter,
                style = stroke,
            )
            drawLine(
                color = SageEucalyptus,
                start = Offset(w * 0.5f, ringCenter.y + ringRadius),
                end = Offset(w * 0.5f, h * 0.88f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = SageEucalyptus,
                start = Offset(w * 0.25f, h * 0.44f),
                end = Offset(w * 0.75f, h * 0.44f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            drawArc(
                color = SageEucalyptus,
                startAngle = 12f,
                sweepAngle = 156f,
                useCenter = false,
                topLeft = Offset(w * 0.09f, h * 0.34f),
                size = Size(w * 0.82f, h * 0.54f),
                style = stroke,
            )
            drawCircle(
                color = WarmTerracotta,
                radius = strokeWidth * 0.62f,
                center = Offset(w * 0.5f, h * 0.44f),
            )
        }
    }
}

private fun exportFocusReceiptToCache(
    context: Context,
    data: FocusReceiptData,
): Result<android.net.Uri> = runCatching {
    val bitmap = renderFocusReceiptBitmap(context, data)
    try {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "anchor_focus_receipt.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    } finally {
        bitmap.recycle()
    }
}

private fun launchReceiptShareSheet(
    context: Context,
    imageUri: android.net.Uri,
    data: FocusReceiptData,
) {
    val caption = buildString {
        append("Anchor Focus Receipt — ${data.consistencyTier}\n")
        append("${data.streakDays}-day Focus Integrity · ${data.clarityXp} Clarity XP · ${data.minutesReclaimed} min reclaimed")
        if (data.completedSessionMinutes != null) {
            append("\nJust completed a ${data.completedSessionMinutes}-minute intentional session.")
        }
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, imageUri)
        putExtra(Intent.EXTRA_TEXT, caption)
        clipData = ClipData.newRawUri("Anchor Focus Receipt", imageUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, "Share Anchor Focus Receipt").apply {
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { context.startActivity(chooser) }
}

private fun renderFocusReceiptBitmap(
    context: Context,
    data: FocusReceiptData,
): Bitmap {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val alabaster = 0xFFF8F6F1.toInt()
    val sandstoneElevated = 0xFFF3F0E9.toInt()
    val hairlineLight = 0xFFDCD6C8.toInt()
    val deepCharcoal = 0xFF1E2328.toInt()
    val mutedCharcoal = 0xFF5A626A.toInt()
    val sageEucalyptus = 0xFF2D6A5B.toInt()
    val sageContainer = 0xFFDDEAE6.toInt()
    val onSageContainer = 0xFF14382F.toInt()
    val warmTerracotta = 0xFFC86D3B.toInt()

    val serifTypeface = runCatching { ResourcesCompat.getFont(context, R.font.newsreader) }
        .getOrNull() ?: Typeface.SERIF
    val sansTypeface = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }
        .getOrNull() ?: Typeface.SANS_SERIF
    val monoTypeface = runCatching { ResourcesCompat.getFont(context, R.font.dm_mono) }
        .getOrNull() ?: Typeface.MONOSPACE

    // Warm Alabaster background
    canvas.drawColor(alabaster)

    // Thin Sage Eucalyptus editorial frame
    val margin = 48f
    val cardRect = RectF(margin, margin, width - margin, height - margin)
    val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = alabaster
        style = Paint.Style.FILL
    }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = sageEucalyptus
        style = Paint.Style.STROKE
        strokeWidth = 4.5f
    }
    canvas.drawRoundRect(cardRect, 48f, 48f, cardFillPaint)
    canvas.drawRoundRect(cardRect, 48f, 48f, cardBorderPaint)

    val innerLeft = 112f
    val innerRight = width - 112f

    // Emblem at top-left
    val discCenterX = innerLeft + 56f
    val discCenterY = 170f
    val discRadius = 56f
    canvas.drawCircle(
        discCenterX,
        discCenterY,
        discRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageContainer
            style = Paint.Style.FILL
        },
    )
    canvas.drawCircle(
        discCenterX,
        discCenterY,
        discRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = hairlineLight
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        },
    )

    val emblemSize = 64f
    val ex = discCenterX - emblemSize / 2f
    val ey = discCenterY - emblemSize / 2f
    val emblemStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = sageEucalyptus
        style = Paint.Style.STROKE
        strokeWidth = emblemSize * 0.085f
        strokeCap = Paint.Cap.ROUND
    }
    val ringR = emblemSize * 0.14f
    val ringCx = ex + emblemSize * 0.5f
    val ringCy = ey + emblemSize * 0.16f
    canvas.drawCircle(ringCx, ringCy, ringR, emblemStroke)
    canvas.drawLine(ringCx, ringCy + ringR, ringCx, ey + emblemSize * 0.88f, emblemStroke)
    canvas.drawLine(ex + emblemSize * 0.25f, ey + emblemSize * 0.44f, ex + emblemSize * 0.75f, ey + emblemSize * 0.44f, emblemStroke)
    val arcRect = RectF(
        ex + emblemSize * 0.09f,
        ey + emblemSize * 0.34f,
        ex + emblemSize * 0.91f,
        ey + emblemSize * 0.88f,
    )
    canvas.drawArc(arcRect, 12f, 156f, false, emblemStroke)
    canvas.drawCircle(
        ex + emblemSize * 0.5f,
        ey + emblemSize * 0.44f,
        emblemSize * 0.052f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = warmTerracotta
            style = Paint.Style.FILL
        },
    )

    // Consistency Tier badge at top-right
    val tierBadgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = onSageContainer
        typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        textSize = 30f
    }
    val badgeTextWidth = tierBadgeTextPaint.measureText(data.consistencyTier)
    val badgePadX = 34f
    val badgeHeight = 64f
    val badgeRect = RectF(
        innerRight - (badgeTextWidth + badgePadX * 2f),
        discCenterY - badgeHeight / 2f,
        innerRight,
        discCenterY + badgeHeight / 2f,
    )
    canvas.drawRoundRect(
        badgeRect,
        100f,
        100f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageContainer
            style = Paint.Style.FILL
        },
    )
    canvas.drawRoundRect(
        badgeRect,
        100f,
        100f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageEucalyptus
            alpha = 90
            style = Paint.Style.STROKE
            strokeWidth = 2f
        },
    )
    canvas.drawText(
        data.consistencyTier,
        badgeRect.left + badgePadX,
        badgeRect.centerY() + 10f,
        tierBadgeTextPaint,
    )

    // Eyebrow
    val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = sageEucalyptus
        typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        textSize = 26f
        letterSpacing = 0.14f
    }
    canvas.drawText("MINDFUL FOCUS LEDGER", innerLeft, 310f, eyebrowPaint)

    // Serif Header
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = deepCharcoal
        typeface = Typeface.create(serifTypeface, Typeface.NORMAL)
        textSize = 72f
    }
    canvas.drawText("Anchor Focus Receipt", innerLeft, 396f, titlePaint)

    val subtitleText = if (data.completedSessionMinutes != null) {
        "Completed ${data.completedSessionMinutes}-minute intentional session · ${data.displayName.ifBlank { "Focused Mind" }}"
    } else {
        "Intentional attention summary · ${data.displayName.ifBlank { "Focused Mind" }}"
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedCharcoal
        typeface = sansTypeface
        textSize = 31f
    }
    canvas.drawText(subtitleText, innerLeft, 456f, subtitlePaint)

    // Hairline rule
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = hairlineLight
        strokeWidth = 2.5f
    }
    canvas.drawLine(innerLeft, 506f, innerRight, 506f, dividerPaint)

    // 2x2 Metric Grid
    val colGap = 28f
    val rowGap = 28f
    val tileWidth = (innerRight - innerLeft - colGap) / 2f
    val tileHeight = 248f
    val row1Top = 556f
    val row2Top = row1Top + tileHeight + rowGap

    fun drawStatTile(
        left: Float,
        top: Float,
        label: String,
        value: String,
        useSerif: Boolean,
    ) {
        val rect = RectF(left, top, left + tileWidth, top + tileHeight)
        canvas.drawRoundRect(
            rect,
            32f,
            32f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sandstoneElevated
                style = Paint.Style.FILL
            },
        )
        canvas.drawRoundRect(
            rect,
            32f,
            32f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = hairlineLight
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            },
        )
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedCharcoal
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            textSize = 24f
            letterSpacing = 0.08f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sageEucalyptus
            typeface = if (useSerif) {
                Typeface.create(serifTypeface, Typeface.BOLD)
            } else {
                Typeface.create(monoTypeface, Typeface.BOLD)
            }
            textSize = if (useSerif && value.length > 13) 42f else 50f
        }
        canvas.drawText(label, left + 34f, top + 72f, lblPaint)
        canvas.drawText(value, left + 34f, top + 168f, valPaint)
    }

    drawStatTile(innerLeft, row1Top, "CONSISTENCY TIER", data.consistencyTier, useSerif = true)
    drawStatTile(innerLeft + tileWidth + colGap, row1Top, "FOCUS INTEGRITY", "${data.streakDays} days", useSerif = false)
    drawStatTile(innerLeft, row2Top, "CLARITY XP", "${data.clarityXp} XP", useSerif = false)
    drawStatTile(innerLeft + tileWidth + colGap, row2Top, "FOCUS RECLAIMED", "${data.minutesReclaimed} min", useSerif = false)

    // Bottom editorial signoff
    canvas.drawLine(innerLeft, 1146f, innerRight, 1146f, dividerPaint)

    val footerLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = deepCharcoal
        typeface = Typeface.create(sansTypeface, Typeface.BOLD)
        textSize = 26f
        letterSpacing = 0.1f
    }
    val footerRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedCharcoal
        typeface = serifTypeface
        textSize = 30f
        textAlign = Paint.Align.RIGHT
    }
    canvas.drawText("ANCHOR", innerLeft, 1218f, footerLeftPaint)
    canvas.drawText("Held space before impulse.", innerRight, 1218f, footerRightPaint)

    return bitmap
}

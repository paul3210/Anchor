package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AnchorTheme

/**
 * Calm minimalist geometric anchor emblem drawn in vector canvas so it adapts crisply
 * to both Warm Alabaster and Deep Slate backgrounds.
 */
@Composable
fun AnchorEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    showSoftDisc: Boolean = true,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentDot = AnchorTheme.extendedColors.alertAccent
    val discColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    val hairlineColor = AnchorTheme.extendedColors.hairlineBorder
    val description = stringResource(R.string.emblem_cd)

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (showSoftDisc) {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(discColor)
                    .border(BorderStroke(1.dp, hairlineColor), CircleShape),
            )
        }
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val w = this.size.width
            val h = this.size.height
            val strokeWidth = w * 0.085f
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

            // Top anchor ring
            val ringRadius = w * 0.14f
            val ringCenter = Offset(w * 0.5f, h * 0.16f)
            drawCircle(
                color = primaryColor,
                radius = ringRadius,
                center = ringCenter,
                style = stroke,
            )

            // Central vertical shank
            drawLine(
                color = primaryColor,
                start = Offset(w * 0.5f, ringCenter.y + ringRadius),
                end = Offset(w * 0.5f, h * 0.88f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )

            // Crossbar stock
            drawLine(
                color = primaryColor,
                start = Offset(w * 0.25f, h * 0.44f),
                end = Offset(w * 0.75f, h * 0.44f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )

            // Curved lower fluke arc
            drawArc(
                color = primaryColor,
                startAngle = 12f,
                sweepAngle = 156f,
                useCenter = false,
                topLeft = Offset(w * 0.09f, h * 0.34f),
                size = Size(w * 0.82f, h * 0.54f),
                style = stroke,
            )

            // Subtle terracotta pause point at the crossbar nexus
            drawCircle(
                color = accentDot,
                radius = strokeWidth * 0.62f,
                center = Offset(w * 0.5f, h * 0.44f),
            )
        }
    }
}

/**
 * Editorial Sandstone (Light) / Elevated Charcoal (Dark) card with 20.dp radius
 * and a refined 1.dp hairline border.
 */
@Composable
fun AnchorCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AnchorTheme.extendedColors.cardBackground,
    borderColor: Color = AnchorTheme.extendedColors.hairlineBorder,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Quiet editorial uppercase eyebrow pill badge.
 */
@Composable
fun EditorialBadge(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.primary,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(100.dp),
        color = AnchorTheme.extendedColors.cardBackground,
        border = BorderStroke(1.dp, AnchorTheme.extendedColors.hairlineBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = AnchorTheme.extendedColors.mutedText,
            )
        }
    }
}

/**
 * Full-width Sage pill primary action button matching Anchor's calm aesthetic.
 */
@Composable
fun AnchorPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = "primary_button",
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(100.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = AnchorTheme.extendedColors.hairlineBorder,
            disabledContentColor = AnchorTheme.extendedColors.mutedText,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

package com.shawon.focuslock.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun FocusCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = FocusSpacing.lg,
    containerColor: Color = FocusTheme.palette.surface,
    strokeColor: Color? = FocusTheme.palette.surfaceStroke.copy(alpha = if (FocusTheme.palette.isDark) 0.78f else 0.52f),
    cornerRadius: Dp = FocusRadius.card,
    hero: Boolean = false,
    accentEdgeColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val animate = FocusTheme.animationsEnabled
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (animate && onClick != null && pressed) 0.985f else 1f,
        animationSpec = if (animate) FocusMotion.SpringSnappy else tween(0),
        label = "cardPressScale",
    )

    val bgBrush = if (hero && containerColor == FocusTheme.palette.surface) {
        Brush.verticalGradient(
            colors = listOf(
                FocusTheme.palette.surfaceElevated.copy(alpha = if (FocusTheme.palette.isDark) 0.85f else 0.42f),
                FocusTheme.palette.surface,
            ),
        )
    } else {
        null
    }

    var mod = modifier
        .fillMaxWidth()
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)

    mod = if (bgBrush != null) mod.background(bgBrush) else mod.background(containerColor)

    val effectiveStroke = if (hero && strokeColor != null) {
        FocusTheme.palette.accent.copy(alpha = if (FocusTheme.palette.isDark) 0.19f else 0.16f)
    } else {
        strokeColor
    }
    if (effectiveStroke != null) {
        mod = mod.border(BorderStroke(if (hero) 0.9.dp else 0.75.dp, effectiveStroke), shape)
    }
    if (onClick != null) {
        mod = mod.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick,
        )
    }

    if (accentEdgeColor != null) {
        Row(modifier = mod.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(accentEdgeColor),
            )
            Column(modifier = Modifier.weight(1f).padding(padding), content = content)
        }
    } else {
        Column(modifier = mod.padding(padding), content = content)
    }
}

@Composable
fun FocusDivider(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = horizontalPadding),
        thickness = 0.75.dp,
        color = FocusTheme.palette.surfaceStroke.copy(alpha = 0.72f),
    )
}

@Composable
fun StatusPill(
    label: String,
    tint: Color,
    background: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(FocusRadius.pill)
    var mod = modifier
        .clip(shape)
        .background(background)
        .border(BorderStroke(0.55.dp, tint.copy(alpha = 0.22f)), shape)
    if (onClick != null) mod = mod.clickable(onClick = onClick)
    Row(
        modifier = mod.padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        } else {
            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(tint))
        }
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun FocusTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(imageVector = AppIcons.Back, contentDescription = "Back", tint = FocusTheme.palette.textPrimary, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(4.dp))
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = FocusTheme.palette.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailing != null) trailing()
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = title, style = MaterialTheme.typography.labelMedium, color = FocusTheme.palette.textMuted)
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium,
                color = FocusTheme.palette.accent,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(52.dp).clip(CircleShape).background(FocusTheme.palette.surfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = FocusTheme.palette.textSecondary, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = FocusTheme.palette.textPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = FocusTheme.palette.textSecondary, textAlign = TextAlign.Center)
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            PrimaryActionButton(text = actionText, onClick = onAction, modifier = Modifier.width(196.dp))
        }
    }
}

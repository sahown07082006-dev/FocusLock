package com.shawon.focuslock.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun FocusChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    pill: Boolean = true,
) {
    val animate = FocusTheme.animationsEnabled
    val duration = if (animate) 160 else 0

    val bg by animateColorAsState(
        targetValue = if (selected) FocusTheme.palette.accent else FocusTheme.palette.surface,
        animationSpec = tween(durationMillis = duration),
        label = "chipBg",
    )
    val content by animateColorAsState(
        targetValue = if (selected) FocusTheme.palette.onAccent else FocusTheme.palette.textSecondary,
        animationSpec = tween(durationMillis = duration),
        label = "chipContent",
    )
    val strokeColor by animateColorAsState(
        targetValue = if (selected) FocusTheme.palette.accent else FocusTheme.palette.surfaceStroke,
        animationSpec = tween(durationMillis = duration),
        label = "chipStroke",
    )

    val shape = RoundedCornerShape(if (pill) FocusRadius.pill else FocusRadius.md)
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(BorderStroke(0.85.dp, strokeColor), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun FocusSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animate = FocusTheme.animationsEnabled
    val duration = if (animate) 170 else 0
    val outerShape = RoundedCornerShape(FocusRadius.md)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(FocusTheme.palette.surface)
            .border(BorderStroke(0.75.dp, FocusTheme.palette.surfaceStroke.copy(alpha = 0.8f)), outerShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) FocusTheme.palette.surfaceElevated else Color.Transparent,
                animationSpec = tween(durationMillis = duration),
                label = "segBg",
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) FocusTheme.palette.accent else FocusTheme.palette.textSecondary,
                animationSpec = tween(durationMillis = duration),
                label = "segText",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(FocusRadius.sm))
                    .background(bg)
                    .clickable { onSelected(index) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun FocusSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = FocusTheme.palette.onAccent,
            checkedTrackColor = FocusTheme.palette.accent,
            checkedBorderColor = FocusTheme.palette.accent,
            uncheckedThumbColor = FocusTheme.palette.textSecondary,
            uncheckedTrackColor = FocusTheme.palette.surfaceElevated,
            uncheckedBorderColor = FocusTheme.palette.surfaceStroke,
        ),
    )
}

@Composable
fun FocusListRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = FocusTheme.palette.accent,
    titleColor: Color = FocusTheme.palette.textPrimary,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    var mod = modifier.fillMaxWidth()
    if (onClick != null) {
        mod = mod.clickable(onClick = onClick)
    }
    Row(
        modifier = mod.padding(horizontal = FocusSpacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(FocusRadius.sm))
                    .background(FocusTheme.palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = titleColor,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

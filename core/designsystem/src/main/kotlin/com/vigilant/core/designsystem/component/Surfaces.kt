package com.vigilant.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.designsystem.theme.VigilantTextStyles
import com.vigilant.core.designsystem.theme.avatarTint

@Composable
fun VigilantCard(
    modifier: Modifier = Modifier,
    radius: Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    spacing: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Vigilant.colors.surface)
            .border(1.dp, Vigilant.colors.outline, shape)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** Card holding a list of rows separated by hairlines. */
@Composable
fun VigilantListCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    VigilantCard(modifier = modifier, contentPadding = PaddingValues(0.dp), spacing = 0.dp, content = content)
}

@Composable
fun RowDivider() = HorizontalDivider(thickness = 1.dp, color = Vigilant.colors.outline)

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = VigilantTextStyles.SectionLabel,
        color = Vigilant.colors.textSecondary,
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

/** Letter avatar tinted per package, as drawn in the design. */
@Composable
fun AppAvatar(label: String, key: String, modifier: Modifier = Modifier, size: Dp = 40.dp, muted: Boolean = false) {
    val tint = if (muted) Vigilant.colors.textSecondary else avatarTint(key)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(tint),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label.firstOrNull()?.uppercase() ?: "?",
            color = Vigilant.colors.onAccent,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.4f).sp,
        )
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    footer: String? = null,
    footerColor: Color = Vigilant.colors.textSecondary,
    progress: Float? = null,
    progressColor: Color = Vigilant.colors.accent,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Vigilant.colors.surfaceRaised)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = Vigilant.colors.textSecondary)
        Text(value, style = VigilantTextStyles.MetricMedium, color = Vigilant.colors.text, maxLines = 1)
        if (progress != null) ProgressBar(progress, progressColor)
        if (footer != null) Text(footer, style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = footerColor)
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Vigilant.colors.outline),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(4.dp)
                .background(color),
        )
    }
}

/** Bordered stat card used in the details grid. */
@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    VigilantCard(modifier = modifier, contentPadding = PaddingValues(12.dp), spacing = 4.dp) {
        Text(label, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = Vigilant.colors.textSecondary)
        Text(value, style = VigilantTextStyles.MetricLarge, color = Vigilant.colors.text, maxLines = 1)
    }
}

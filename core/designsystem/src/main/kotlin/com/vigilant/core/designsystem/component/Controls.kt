package com.vigilant.core.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.designsystem.theme.VigilantTextStyles

/** 52x32 switch from the design. Whole-row toggling is left to callers via [Modifier.toggleable]. */
@Composable
fun VigilantSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    val track by animateColorAsState(if (checked) Vigilant.colors.accent else Vigilant.colors.outline, label = "track")
    val offset by animateDpAsState(if (checked) 20.dp else 0.dp, label = "thumb")
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(track)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { this.contentDescription = contentDescription }
            .padding(3.dp),
    ) {
        Box(
            Modifier
                .offset(x = offset)
                .size(26.dp)
                .clip(CircleShape)
                .background(Vigilant.colors.text),
        )
    }
}

/** Rounded pill used for filters ("Todos", "Segundo plano", ...). */
@Composable
fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Vigilant.colors
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) c.accent else c.surface)
            .border(1.dp, if (selected) c.accent else c.outline, RoundedCornerShape(18.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium), color = if (selected) c.onAccent else c.text, maxLines = 1)
    }
}

/** Segmented control on a dark track (chart metric, limits). */
@Composable
fun <T> SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 32.dp,
    fill: Boolean = false,
) {
    val c = Vigilant.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(c.background)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            Box(
                modifier = Modifier
                    .then(if (fill) Modifier.weight(1f) else Modifier.defaultMinSize(minWidth = 52.dp))
                    .height(itemHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (on) c.outline else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(value) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (on) c.text else c.textSecondary, maxLines = 1)
            }
        }
    }
}

enum class ButtonTone { Primary, Danger, Outline, DangerSoft, Ghost }

@Composable
fun VigilantButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ButtonTone = ButtonTone.Primary,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    leading: ImageVector? = null,
) {
    val c = Vigilant.colors
    val (bg, fg, border) = when (tone) {
        ButtonTone.Primary -> Triple(c.accent, c.onAccent, null)
        ButtonTone.Danger -> Triple(c.danger, c.onAccent, null)
        ButtonTone.Outline -> Triple(Color.Transparent, c.text, BorderStroke(1.dp, c.outline))
        ButtonTone.DangerSoft -> Triple(c.dangerSurface, c.danger, BorderStroke(1.dp, c.dangerOutline))
        ButtonTone.Ghost -> Triple(Color.Transparent, c.accent, null)
    }
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (enabled) bg else c.surfaceRaised)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = if (enabled) fg else c.textSecondary
        if (leading != null) Icon(leading, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(text, color = color, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** Square 44dp icon button with optional outline, used in headers and list rows. */
@Composable
fun VigilantIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ButtonTone = ButtonTone.Outline,
    iconSize: Dp = 20.dp,
) {
    val c = Vigilant.colors
    val shape = RoundedCornerShape(12.dp)
    val (bg, fg, border) = when (tone) {
        ButtonTone.Outline -> Triple(c.surface, c.text, c.outline)
        ButtonTone.DangerSoft -> Triple(c.dangerSurface, c.danger, c.dangerOutline)
        else -> Triple(Color.Transparent, c.text, null)
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(shape)
            .background(bg)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
    }
}

/** Selectable card used for radio groups (profiles, kill mode). */
@Composable
fun RadioCard(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val c = Vigilant.colors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) c.surfaceSelected else c.surfaceRaised)
            .border(1.dp, if (selected) c.accent else c.outline, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun RadioDot(selected: Boolean) {
    val c = Vigilant.colors
    Box(
        Modifier
            .size(18.dp)
            .clip(CircleShape)
            .border(if (selected) 5.dp else 2.dp, if (selected) c.accent else c.textSecondary, CircleShape),
    )
}

/** Title + hint + trailing control row inside a list card. */
@Composable
fun SettingRow(
    title: String,
    hint: String?,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Vigilant.colors.text)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = Vigilant.colors.textSecondary)
        }
        trailing()
    }
}

@Composable
fun Stepper(value: String, onDecrement: () -> Unit, onIncrement: () -> Unit, decrementLabel: String, incrementLabel: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        StepperButton("−", decrementLabel, onDecrement)
        Text(value, style = VigilantTextStyles.MetricMedium, color = Vigilant.colors.text, textAlign = TextAlign.Center, modifier = Modifier.width(52.dp))
        StepperButton("+", incrementLabel, onIncrement)
    }
}

@Composable
private fun StepperButton(symbol: String, label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(40.dp)
            .clip(shape)
            .background(Vigilant.colors.surfaceRaised)
            .border(1.dp, Vigilant.colors.outline, shape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Text(symbol, color = Vigilant.colors.text, style = MaterialTheme.typography.titleLarge) }
}

/** Small colored label ("Impacto alto"). */
@Composable
fun Badge(text: String, fg: Color, bg: Color) {
    Text(
        text,
        color = fg,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** Removable chip ("WhatsApp ×"). */
@Composable
fun RemovableChip(label: String, removeLabel: String, onRemove: () -> Unit) {
    val c = Vigilant.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.height(36.dp).clip(shape).background(c.surfaceRaised).border(1.dp, c.outline, shape).padding(start = 12.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium), color = c.text)
        Box(
            Modifier.size(32.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = removeLabel, onClick = onRemove)
                .semantics { contentDescription = removeLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(com.vigilant.core.designsystem.icon.VigilantIcons.Close, null, tint = c.textSecondary, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
fun DashedAddChip(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier.height(36.dp).clip(shape).border(1.dp, Vigilant.colors.outline, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = Vigilant.colors.accent, style = MaterialTheme.typography.labelLarge) }
}

val ScreenPadding = PaddingValues(horizontal = 16.dp)

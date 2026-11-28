package com.vigilant.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.designsystem.theme.VigilantTextStyles
import com.vigilant.core.domain.OverlayText
import com.vigilant.core.model.BatteryState
import com.vigilant.core.model.CpuUsage
import com.vigilant.core.model.DeviceSnapshot
import com.vigilant.core.model.MemoryUsage
import com.vigilant.core.model.OverlayMetric
import com.vigilant.core.model.OverlayPosition
import com.vigilant.core.model.StorageUsage
import com.vigilant.core.model.ThermalState
import com.vigilant.core.model.ThermalStatus

/** Sample readings for the live preview (the real overlay shows the device's own). */
private val PreviewSnapshot = DeviceSnapshot(
    timestampMs = 0,
    cpu = CpuUsage(42.4f, 8),
    memory = MemoryUsage(totalBytes = 100, availableBytes = 37, lowMemory = false),
    battery = BatteryState(80, false, 30f),
    thermal = ThermalState(38f, ThermalStatus.NORMAL),
    storage = StorageUsage(1, 1),
)

/** 3×3 screen grid; the center cell is the content area, not a position. */
private val Grid = listOf(
    listOf(OverlayPosition.TOP_START, OverlayPosition.TOP_CENTER, OverlayPosition.TOP_END),
    listOf(OverlayPosition.MIDDLE_START, null, OverlayPosition.MIDDLE_END),
    listOf(OverlayPosition.BOTTOM_START, OverlayPosition.BOTTOM_CENTER, OverlayPosition.BOTTOM_END),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverlayCard(
    metrics: Set<OverlayMetric>,
    position: OverlayPosition,
    onMetric: (OverlayMetric, Boolean) -> Unit,
    onPosition: (OverlayPosition) -> Unit,
) {
    val c = Vigilant.colors
    VigilantCard(spacing = 14.dp) {
        Text("O que mostrar", style = MaterialTheme.typography.bodyLarge, color = c.text)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OverlayMetric.entries.forEach { m -> MetricChip(m, m in metrics, onMetric) }
        }
        if (OverlayMetric.FPS in metrics) {
            Text("FPS é o que a tela está entregando; o FPS interno de um jogo não é exposto pelo Android.", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            PositionPicker(position, onPosition)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Posição na tela", style = MaterialTheme.typography.bodyLarge, color = c.text)
                Text("Toque onde o monitor deve ficar: ${position.label}.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                Text("Prévia", style = MaterialTheme.typography.labelMedium, color = c.textSecondary, modifier = Modifier.padding(top = 6.dp))
                Text(
                    OverlayText.format(PreviewSnapshot, fps = 60, metrics = metrics),
                    style = VigilantTextStyles.Mono.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                    color = c.text,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(c.surfaceRaised).border(1.dp, c.accent, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun MetricChip(metric: OverlayMetric, selected: Boolean, onMetric: (OverlayMetric, Boolean) -> Unit) {
    val c = Vigilant.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .height(36.dp)
            .clip(shape)
            .background(if (selected) c.surfaceSelected else c.surface)
            .border(1.dp, if (selected) c.accent else c.outline, shape)
            .toggleable(value = selected, role = Role.Checkbox) { onMetric(metric, it) }
            .semantics { contentDescription = "Mostrar ${metric.label} no monitor" }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected) Icon(VigilantIcons.Check, null, tint = c.accent, modifier = Modifier.size(14.dp))
        Text(metric.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium), color = if (selected) c.text else c.textSecondary)
    }
}

/** A phone outline split 3×3: each outer cell is a position. */
@Composable
private fun PositionPicker(selected: OverlayPosition, onPosition: (OverlayPosition) -> Unit) {
    val c = Vigilant.colors
    Column(
        Modifier
            .width(96.dp)
            .aspectRatio(0.55f)
            .clip(RoundedCornerShape(14.dp))
            .background(c.background)
            .border(2.dp, c.outline, RoundedCornerShape(14.dp))
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Grid.forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                row.forEach { pos ->
                    Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (pos != null) {
                            val on = pos == selected
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (on) c.surfaceSelected else androidx.compose.ui.graphics.Color.Transparent)
                                    .selectable(on, role = Role.RadioButton) { onPosition(pos) }
                                    .semantics { contentDescription = "Posição: ${pos.label}" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(if (on) 12.dp else 6.dp).clip(CircleShape).background(if (on) c.accent else c.outline))
                            }
                        }
                    }
                }
            }
        }
    }
}

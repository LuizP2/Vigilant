package com.vigilant.feature.presets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.vigilant.core.common.Format
import com.vigilant.core.designsystem.component.ActionToast
import com.vigilant.core.designsystem.component.ButtonTone
import com.vigilant.core.designsystem.component.SectionHeader
import com.vigilant.core.designsystem.component.SegmentedControl
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.model.ActiveMode
import com.vigilant.core.model.IdleThresholds
import com.vigilant.core.model.Preset

@Composable
fun PresetsRoute(onEdit: (Long?) -> Unit, viewModel: PresetsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val active by viewModel.active.collectAsStateWithLifecycle()
    val eligible by viewModel.eligible.collectAsStateWithLifecycle()
    val autoModes by viewModel.autoModes.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    PresetsScreen(
        state = state,
        active = active,
        eligible = eligible,
        presets = viewModel.items.collectAsLazyPagingItems(),
        onIdle = viewModel::setIdle,
        onClean = viewModel::clean,
        onApply = viewModel::apply,
        onDeactivate = viewModel::deactivate,
        onEdit = onEdit,
        onDismissMessage = viewModel::dismissMessage,
        autoModes = autoModes,
        onAutoModes = viewModel::setAutoModes,
    )
}

@Composable
fun PresetsScreen(
    state: PresetsUiState,
    active: ActiveMode?,
    eligible: Int,
    presets: LazyPagingItems<Preset>,
    onIdle: (Int) -> Unit,
    onClean: () -> Unit,
    onApply: (Preset) -> Unit,
    onDeactivate: () -> Unit,
    onEdit: (Long?) -> Unit,
    onDismissMessage: () -> Unit,
    autoModes: Boolean = true,
    onAutoModes: (Boolean) -> Unit = {},
) {
    val c = Vigilant.colors
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header") {
                Column(Modifier.padding(start = 4.dp, top = 20.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Modos", style = MaterialTheme.typography.headlineMedium, color = c.text)
                    Text("Otimize o aparelho para cada momento", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                }
            }
            if (active != null) {
                item(key = "active") { ActiveBanner(active, state.busy, onDeactivate) }
            }
            item(key = "clean") { QuickCleanCard(state, eligible, onIdle, onClean) }
            item(key = "auto-modes") {
                VigilantCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Ativar modos ao abrir apps", style = MaterialTheme.typography.bodyLarge, color = c.text)
                            Text("Ex.: o Jogo liga sozinho ao abrir o Free Fire. Escolha os apps de cada modo tocando nele.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        com.vigilant.core.designsystem.component.VigilantSwitch(autoModes, onAutoModes, "Ativar modos ao abrir apps")
                    }
                }
            }
            item(key = "presets-title") {
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader("Seus modos", Modifier.weight(1f))
                    VigilantButton("+ Novo modo", { onEdit(null) }, tone = ButtonTone.Ghost, height = 36.dp)
                }
            }
            items(count = presets.itemCount, key = presets.itemKey { it.id }) { i ->
                presets[i]?.let { p ->
                    PresetCard(
                        preset = p,
                        isActive = active?.presetId == p.id,
                        busy = state.busy,
                        onApply = { onApply(p) },
                        onEdit = { onEdit(p.id) },
                    )
                }
            }
            item(key = "footnote") {
                Text(
                    "Sem root, o Android não deixa mudar frequência da CPU ou taxa de atualização da tela. Os modos atuam no que é permitido: apps em segundo plano, Não perturbe, monitor e limites do Vigilant.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }
        state.message?.let {
            ActionToast(it, actionLabel = "OK", onAction = onDismissMessage, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
        }
    }
}

@Composable
private fun ActiveBanner(active: ActiveMode, busy: Boolean, onDeactivate: () -> Unit) {
    val c = Vigilant.colors
    VigilantCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(c.accent))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Modo ${active.presetName} ativo", style = MaterialTheme.typography.bodyLarge, color = c.text)
                Text("Desativar restaura seus ajustes anteriores", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
            VigilantButton("Desativar", onDeactivate, tone = ButtonTone.Outline, height = 36.dp, enabled = !busy)
        }
    }
}

@Composable
private fun QuickCleanCard(state: PresetsUiState, eligible: Int, onIdle: (Int) -> Unit, onClean: () -> Unit) {
    val c = Vigilant.colors
    VigilantCard(radius = 16.dp, contentPadding = PaddingValues(16.dp), spacing = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(VigilantIcons.Sparkle, null, tint = c.accent, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Limpeza rápida", style = MaterialTheme.typography.titleMedium, color = c.text)
                Text("Encerra apps fora do sistema parados em segundo plano há mais de:", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
        }
        SegmentedControl(
            options = IdleThresholds.Options.map { it to idleLabel(it) },
            selected = state.idleMinutes,
            onSelect = onIdle,
            itemHeight = 36.dp,
            fill = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (eligible == 0) "Nada para limpar agora" else Format.plural(eligible, "app elegível", "apps elegíveis"),
                style = MaterialTheme.typography.bodyMedium,
                color = if (eligible == 0) c.textSecondary else c.text,
                modifier = Modifier.weight(1f),
            )
            VigilantButton(if (state.busy) "Limpando…" else "Limpar agora", onClean, enabled = !state.busy && eligible > 0, height = 40.dp)
        }
        Text("Apps do sistema e da lista “Nunca encerrar” são ignorados.", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
    }
}

@Composable
private fun PresetCard(preset: Preset, isActive: Boolean, busy: Boolean, onApply: () -> Unit, onEdit: () -> Unit) {
    val c = Vigilant.colors
    VigilantCard(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClickLabel = "Editar ${preset.name}", onClick = onEdit),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (isActive) c.accent else c.surfaceRaised),
                contentAlignment = Alignment.Center,
            ) { Icon(preset.icon.vector(), null, tint = if (isActive) c.onAccent else c.accent, modifier = Modifier.size(22.dp)) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(preset.name, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    preset.summary().joinToString(" · ").ifEmpty { "Sem ações configuradas" },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            VigilantButton(
                if (isActive) "Ativo" else "Aplicar",
                onApply,
                tone = if (isActive) ButtonTone.Outline else ButtonTone.Primary,
                height = 40.dp,
                enabled = !busy,
            )
        }
    }
}

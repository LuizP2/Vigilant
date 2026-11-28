package com.vigilant.feature.presets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.vigilant.core.designsystem.component.AppPickerSheet
import com.vigilant.core.designsystem.component.ButtonTone
import com.vigilant.core.designsystem.component.DashedAddChip
import com.vigilant.core.designsystem.component.RemovableChip
import com.vigilant.core.designsystem.component.RowDivider
import com.vigilant.core.designsystem.component.SectionHeader
import com.vigilant.core.designsystem.component.SegmentedControl
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.component.VigilantIconButton
import com.vigilant.core.designsystem.component.VigilantListCard
import com.vigilant.core.designsystem.component.VigilantSwitch
import com.vigilant.core.designsystem.component.VigilantTextField
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.IdleThresholds
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.LaunchTarget
import com.vigilant.core.model.Preset
import com.vigilant.core.model.PresetIcon
import com.vigilant.core.model.UsageProfile

private enum class PickerFor { KEEP, LAUNCH, TRIGGER }

@Composable
fun PresetEditorRoute(onDone: () -> Unit, viewModel: PresetEditorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picker by rememberSaveable { mutableStateOf<PickerFor?>(null) }
    LaunchedEffect(state.done) { if (state.done) onDone() }

    PresetEditorScreen(
        state = state,
        onBack = onDone,
        onEdit = viewModel::edit,
        onRemoveKeep = viewModel::removeKeep,
        onAddTrigger = { picker = PickerFor.TRIGGER },
        onRemoveTrigger = viewModel::removeTrigger,
        onAddKeep = { picker = PickerFor.KEEP },
        onPickLaunchApp = { picker = PickerFor.LAUNCH },
        onSave = viewModel::save,
        onDelete = viewModel::delete,
    )

    picker?.let { target ->
        AppPickerSheet(
            title = when (target) {
                PickerFor.KEEP -> "Manter aberto"
                PickerFor.LAUNCH -> "Abrir ao aplicar"
                PickerFor.TRIGGER -> "Ativar este modo ao abrir"
            },
            apps = viewModel.pickable.collectAsLazyPagingItems(),
            onPick = { app ->
                when (target) {
                    PickerFor.KEEP -> viewModel.addKeep(app)
                    PickerFor.LAUNCH -> viewModel.edit { it.copy(launch = LaunchTarget.App(app.packageName, app.label)) }
                    PickerFor.TRIGGER -> viewModel.addTrigger(app)
                }
                picker = null
            },
            onDismiss = { picker = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PresetEditorScreen(
    state: EditorState,
    onBack: () -> Unit,
    onEdit: ((Preset) -> Preset) -> Unit,
    onRemoveKeep: (InstalledApp) -> Unit,
    onAddTrigger: () -> Unit = {},
    onRemoveTrigger: (InstalledApp) -> Unit = {},
    onAddKeep: () -> Unit,
    onPickLaunchApp: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = Vigilant.colors
    val p = state.draft
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            VigilantIconButton(VigilantIcons.Back, "Voltar", onBack, tone = ButtonTone.Ghost, iconSize = 22.dp)
            Text(if (state.isNew) "Novo modo" else "Editar modo", style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.weight(1f).padding(start = 8.dp))
            if (!state.isNew) VigilantIconButton(VigilantIcons.Trash, "Excluir modo", onDelete, tone = ButtonTone.DangerSoft, iconSize = 18.dp)
        }
        if (state.loading) return@Column
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    VigilantTextField(p.name, { name -> onEdit { it.copy(name = name.take(30)) } }, "Nome do modo", isError = state.nameError)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PresetIcon.entries.forEach { icon -> IconChoice(icon, p.icon == icon) { onEdit { it.copy(icon = icon) } } }
                    }
                }
            }
            item {
                Section("Ativar ao abrir") {
                    VigilantCard(spacing = 10.dp) {
                        Text(
                            "Quando um destes apps abrir, o modo liga sozinho; ao sair dele, tudo volta em 10 s.",
                            style = MaterialTheme.typography.bodySmall, color = c.textSecondary,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            p.triggerApps.forEach { app -> RemovableChip(app.label, "Remover ${app.label} da ativação") { onRemoveTrigger(app) } }
                            DashedAddChip("+ Adicionar app de ativação", onAddTrigger)
                        }
                    }
                }
            }
            item {
                Section("Limpeza ao aplicar") {
                    VigilantCard(spacing = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Encerrar apps em segundo plano", style = MaterialTheme.typography.bodyLarge, color = c.text)
                                Text("Só apps fora do sistema, parados há mais de:", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                            VigilantSwitch(p.cleanBackground, { v -> onEdit { it.copy(cleanBackground = v) } }, "Encerrar apps em segundo plano")
                        }
                        if (p.cleanBackground) {
                            SegmentedControl(
                                options = IdleThresholds.Options.map { it to idleLabel(it) },
                                selected = p.idleMinutes,
                                onSelect = { v -> onEdit { it.copy(idleMinutes = v) } },
                                itemHeight = 36.dp, fill = true, modifier = Modifier.fillMaxWidth(),
                            )
                            Text("Manter abertos", style = MaterialTheme.typography.bodyLarge, color = c.text)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                p.keepApps.forEach { app -> RemovableChip(app.label, "Remover ${app.label}") { onRemoveKeep(app) } }
                                DashedAddChip("+ Adicionar app", onAddKeep)
                            }
                        }
                    }
                }
            }
            item {
                Section("Ajustes enquanto ativo") {
                    VigilantListCard {
                        TriStateRow("Não perturbe", p.doNotDisturb) { v -> onEdit { it.copy(doNotDisturb = v) } }
                        RowDivider()
                        TriStateRow("Monitor flutuante", p.floatingMonitor) { v -> onEdit { it.copy(floatingMonitor = v) } }
                        RowDivider()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Pausar sincronização de contas", style = MaterialTheme.typography.bodyLarge, color = c.text)
                                Text("Gmail, Drive e backups param de sincronizar em segundo plano enquanto o modo estiver ativo", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                            VigilantSwitch(p.pauseSync, { v -> onEdit { it.copy(pauseSync = v) } }, "Pausar sincronização de contas")
                        }
                        RowDivider()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Ligar a economia de energia do Android", style = MaterialTheme.typography.bodyLarge, color = c.text)
                                Text("Liga a do próprio celular (com o Shizuku) e desliga ao sair, se foi o modo que ligou", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                            }
                            VigilantSwitch(p.batterySaver, { v -> onEdit { it.copy(batterySaver = v) } }, "Ligar a economia de energia do Android")
                        }
                        RowDivider()
                        ChoiceRow(
                            "Animações (Shizuku)",
                            listOf<Pair<Float?, String>>(null to "Manter", 1f to "Normal", 0.5f to "Rápidas", 0f to "Desligadas"),
                            p.animationScale,
                        ) { v -> onEdit { it.copy(animationScale = v) } }
                        RowDivider()
                        ChoiceRow(
                            "Apps em cache",
                            listOf<Pair<BackgroundLimit?, String>>(null to "Manter") + BackgroundLimit.entries.map { it to it.label() },
                            p.backgroundLimit,
                        ) { v -> onEdit { it.copy(backgroundLimit = v) } }
                        RowDivider()
                        ChoiceRow(
                            "Perfil de amostragem",
                            listOf<Pair<UsageProfile?, String>>(null to "Manter") + UsageProfile.entries.map { it to it.shortLabel() },
                            p.profile,
                        ) { v -> onEdit { it.copy(profile = v) } }
                    }
                }
            }
            item {
                Section("Abrir ao aplicar") {
                    VigilantCard(spacing = 12.dp) {
                        Text(
                            when (val l = p.launch) { null -> "Nada"; LaunchTarget.Camera -> "Câmera padrão"; is LaunchTarget.App -> l.label },
                            style = MaterialTheme.typography.bodyLarge, color = c.text,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VigilantButton("Um app", onPickLaunchApp, tone = ButtonTone.Outline, height = 40.dp, modifier = Modifier.weight(1f))
                            VigilantButton("Câmera", { onEdit { it.copy(launch = LaunchTarget.Camera) } }, tone = ButtonTone.Outline, height = 40.dp, modifier = Modifier.weight(1f))
                            VigilantButton("Nada", { onEdit { it.copy(launch = null) } }, tone = ButtonTone.Outline, height = 40.dp, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        Column(Modifier.background(c.surface)) {
            RowDivider()
            VigilantButton(
                "Salvar modo", onSave,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp).navigationBarsPadding(),
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title)
        content()
    }
}

@Composable
private fun IconChoice(icon: PresetIcon, selected: Boolean, onClick: () -> Unit) {
    val c = Vigilant.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.size(44.dp).clip(shape)
            .background(if (selected) c.surfaceSelected else c.surface)
            .border(1.dp, if (selected) c.accent else c.outline, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "Ícone ${icon.name.lowercase()}" },
        contentAlignment = Alignment.Center,
    ) { Icon(icon.vector(), null, tint = if (selected) c.accent else c.textSecondary, modifier = Modifier.size(22.dp)) }
}

@Composable
private fun TriStateRow(title: String, value: Boolean?, onChange: (Boolean?) -> Unit) =
    ChoiceRow(title, listOf(null to "Manter", true to "Ligar", false to "Desligar"), value, onChange)

@Composable
private fun <T> ChoiceRow(title: String, options: List<Pair<T, String>>, value: T, onChange: (T) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = Vigilant.colors.text)
        SegmentedControl(options, value, onChange, itemHeight = 34.dp, fill = true, modifier = Modifier.fillMaxWidth())
    }
}


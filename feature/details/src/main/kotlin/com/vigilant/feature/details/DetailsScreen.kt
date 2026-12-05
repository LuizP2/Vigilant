package com.vigilant.feature.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vigilant.core.common.Format
import com.vigilant.core.common.SystemIntents
import com.vigilant.core.designsystem.component.ActionToast
import com.vigilant.core.designsystem.component.AppAvatar
import com.vigilant.core.designsystem.component.AxisLabels
import com.vigilant.core.designsystem.component.BarChart
import com.vigilant.core.designsystem.component.ButtonTone
import com.vigilant.core.designsystem.component.LineChart
import com.vigilant.core.designsystem.component.RowDivider
import com.vigilant.core.designsystem.component.SegmentedControl
import com.vigilant.core.designsystem.component.SettingRow
import com.vigilant.core.designsystem.component.StatCard
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.component.VigilantIconButton
import com.vigilant.core.designsystem.component.VigilantListCard
import com.vigilant.core.designsystem.component.VigilantSwitch
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.designsystem.theme.VigilantTextStyles
import com.vigilant.core.model.AppDetails
import com.vigilant.core.model.AppKind
import com.vigilant.core.model.MetricSample
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DetailsRoute(onBack: () -> Unit, viewModel: DetailsViewModel = hiltViewModel()) {
    val details by viewModel.details.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val privileged by viewModel.privileged.collectAsStateWithLifecycle()
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        viewModel.refreshPrivilege()
        onPauseOrDispose { }
    }
    val context = LocalContext.current
    val openSystem = { context.startActivity(SystemIntents.appDetails(viewModel.packageName)) }

    LaunchedEffect(state.message) {
        if (state.message != null) {
            kotlinx.coroutines.delay(3_000)
            viewModel.consumeMessage()
        }
    }

    DetailsScreen(
        details = details,
        history = history,
        state = state,
        onBack = onBack,
        onMetric = viewModel::setMetric,
        onRestrict = viewModel::setRestricted,
        privileged = privileged,
        onStopService = viewModel::stop,
        onNeverKill = viewModel::setNeverKill,
        onForceStop = viewModel::forceStop,
        onOpenSystem = openSystem,
    )
}

@Composable
fun DetailsScreen(
    details: AppDetails?,
    history: List<MetricSample>,
    state: DetailsUiState,
    onBack: () -> Unit,
    onMetric: (ChartMetric) -> Unit,
    onRestrict: (Boolean) -> Unit,
    privileged: Boolean = false,
    onStopService: (String) -> Unit = {},
    onNeverKill: (Boolean) -> Unit,
    onForceStop: () -> Unit,
    onOpenSystem: () -> Unit,
) {
    val c = Vigilant.colors
    Column(Modifier.fillMaxSize()) {
        TopBar(onBack, onOpenSystem)
        Box(Modifier.weight(1f)) {
            if (details == null) {
                Text("Carregando…", color = c.textSecondary, modifier = Modifier.padding(24.dp))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item { Identity(details) }
                    item { Stats(details) }
                    item { HistoryCard(state, history, onMetric) }
                    item { Services(details, privileged, onStopService) }
                    item { ProcessFacts(details) }
                    item {
                        VigilantListCard {
                            SettingRow(
                                "Restringir segundo plano",
                                if (privileged) "Bloqueado pelo próprio Android (Shizuku): o app não roda escondido"
                                else "O Vigilant encerra o app sempre que ele ficar em segundo plano",
                            ) {
                                VigilantSwitch(details.rule.restrictBackground, onRestrict, "Restringir segundo plano")
                            }
                            RowDivider()
                            SettingRow("Nunca encerrar", "Protege o app de qualquer automação") {
                                VigilantSwitch(details.rule.neverKill, onNeverKill, "Nunca encerrar")
                            }
                        }
                    }
                }
            }
            state.message?.let {
                ActionToast(
                    it,
                    actionLabel = if (state.needsSystemSettings) "Abrir" else null,
                    onAction = onOpenSystem,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                )
            }
        }
        BottomActions(details, onOpenSystem, onForceStop)
    }
}

@Composable
private fun TopBar(onBack: () -> Unit, onOpenSystem: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        VigilantIconButton(VigilantIcons.Back, "Voltar para processos", onBack, tone = ButtonTone.Ghost, iconSize = 22.dp)
        Text("Detalhes da execução", style = MaterialTheme.typography.titleMedium, color = Vigilant.colors.text, modifier = Modifier.weight(1f).padding(start = 8.dp))
        Box {
            VigilantIconButton(VigilantIcons.More, "Mais opções", { menu = true }, tone = ButtonTone.Ghost)
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Abrir nas configurações do sistema") }, onClick = { menu = false; onOpenSystem() })
            }
        }
    }
}

@Composable
private fun Identity(d: AppDetails) {
    val c = Vigilant.colors
    val now = remember { System.currentTimeMillis() }
    Row(Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        AppAvatar(d.label, d.packageName, size = 56.dp, muted = d.isSystem)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(d.label, style = MaterialTheme.typography.headlineSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(d.packageName, style = VigilantTextStyles.Mono, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val (color, label) = when (d.kind) {
                AppKind.FOREGROUND -> c.accent to "Em primeiro plano"
                AppKind.BACKGROUND -> c.warning to "Segundo plano · usado " + Format.ago(now, d.lastUsedAtMs)
                AppKind.SYSTEM -> c.textSecondary to "App do sistema"
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                Text(label, style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
    }
}

@Composable
private fun Stats(d: AppDetails) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Uso hoje", Format.duration(d.foregroundTodayMs), Modifier.weight(1f))
            StatCard("Rede (última hora)", d.networkLastHourBytes?.let(Format::bytes) ?: "—", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Armazenamento", d.storage?.let { Format.bytes(it.totalBytes) } ?: "—", Modifier.weight(1f))
            StatCard("Cache", d.storage?.let { Format.bytes(it.cacheBytes) } ?: "—", Modifier.weight(1f))
        }
    }
}

@Composable
private fun HistoryCard(state: DetailsUiState, history: List<MetricSample>, onMetric: (ChartMetric) -> Unit) {
    val c = Vigilant.colors
    VigilantCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Histórico", style = MaterialTheme.typography.bodyLarge, color = c.text)
                Text(if (state.metric == ChartMetric.USAGE) "Este app · 7 dias" else "Aparelho · 15 min", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
            SegmentedControl(
                options = listOf(ChartMetric.CPU to "CPU", ChartMetric.RAM to "RAM", ChartMetric.USAGE to "Uso"),
                selected = state.metric,
                onSelect = onMetric,
            )
        }
        when (state.metric) {
            ChartMetric.USAGE -> {
                BarChart(
                    values = state.usage.map { it.foregroundMs.toFloat() },
                    color = c.accent,
                    description = "Tempo de uso por dia nos últimos 7 dias",
                    modifier = Modifier.fillMaxWidth().height(96.dp),
                )
                val fmt = remember { SimpleDateFormat("EEE", Locale.forLanguageTag("pt-BR")) }
                AxisLabels(state.usage.map { fmt.format(Date(it.startMs)).take(3) })
            }
            else -> {
                val values = history.mapNotNull { if (state.metric == ChartMetric.CPU) it.cpuPercent else it.memoryUsedFraction * 100f }
                if (values.size < 2) {
                    Text("Coletando amostras… o histórico guarda um ponto por minuto.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary, modifier = Modifier.height(96.dp))
                } else {
                    LineChart(
                        values = values,
                        color = if (state.metric == ChartMetric.CPU) c.accent else c.warning,
                        description = if (state.metric == ChartMetric.CPU) "Uso de CPU nos últimos 15 minutos" else "Uso de RAM nos últimos 15 minutos",
                        gridLines = 3,
                        modifier = Modifier.fillMaxWidth().height(96.dp),
                    )
                }
                AxisLabels(listOf("−15 min", "−10 min", "−5 min", "agora"))
            }
        }
    }
}

@Composable
private fun Services(d: AppDetails, privileged: Boolean, onStop: (String) -> Unit) {
    val c = Vigilant.colors
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shown = if (expanded) d.services else d.services.take(SERVICES_PREVIEW)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text("Serviços declarados", style = MaterialTheme.typography.bodyLarge, color = c.text, modifier = Modifier.weight(1f))
            Text(Format.plural(d.services.size, "serviço", "serviços"), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
        }
        if (d.services.isEmpty()) {
            VigilantCard { Text("Este app não declara serviços.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary) }
            return
        }
        VigilantListCard {
            shown.forEachIndexed { i, sv ->
                if (i > 0) RowDivider()
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(sv.simpleName, style = VigilantTextStyles.Mono.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (sv.exported) "Exportado · outros apps podem iniciar" else "Interno", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                    VigilantButton("Parar", { onStop(sv.className) }, tone = ButtonTone.DangerSoft, enabled = privileged, height = 36.dp)
                }
            }
            if (d.services.size > SERVICES_PREVIEW) {
                RowDivider()
                VigilantButton(if (expanded) "Mostrar menos" else "Ver todos (${d.services.size})", { expanded = !expanded }, tone = ButtonTone.Ghost, height = 44.dp, modifier = Modifier.fillMaxWidth())
            }
        }
        if (!privileged) Text("Parar um serviço específico requer o Shizuku (Ajustes › Permissões).", style = MaterialTheme.typography.labelSmall, color = c.textSecondary, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

private const val SERVICES_PREVIEW = 4

@Composable
private fun ProcessFacts(d: AppDetails) {
    val date = remember { SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")) }
    val rows = listOf(
        "UID" to d.uid.toString(),
        "Versão" to (d.versionName ?: "—"),
        "Target SDK" to d.targetSdk.toString(),
        "Instalado em" to date.format(Date(d.installedAtMs)),
        "Atualizado em" to date.format(Date(d.updatedAtMs)),
        "Receivers de boot" to d.bootReceivers.toString(),
    )
    VigilantCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), spacing = 0.dp) {
        Text("Processo", style = MaterialTheme.typography.bodyLarge, color = Vigilant.colors.text, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        rows.forEach { (k, v) ->
            RowDivider()
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(k, style = MaterialTheme.typography.bodyMedium, color = Vigilant.colors.textSecondary, modifier = Modifier.weight(1f))
                Text(v, style = VigilantTextStyles.Mono.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize), color = Vigilant.colors.text, textAlign = TextAlign.End)
            }
        }
    }
}

@Composable
private fun BottomActions(d: AppDetails?, onClearCache: () -> Unit, onForceStop: () -> Unit) {
    Column(Modifier.background(Vigilant.colors.surface)) {
        RowDivider()
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp).navigationBarsPadding(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            VigilantButton(
                "Limpar cache" + (d?.storage?.let { " · " + Format.bytes(it.cacheBytes) } ?: ""),
                onClearCache,
                tone = ButtonTone.Outline,
                modifier = Modifier.weight(1f),
            )
            VigilantButton("Forçar parada", onForceStop, tone = ButtonTone.Danger, enabled = d != null && !d.isSystem && !d.rule.neverKill, modifier = Modifier.weight(1f))
        }
    }
}

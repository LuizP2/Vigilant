package com.vigilant.feature.processes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.vigilant.core.common.Format
import com.vigilant.core.common.SystemIntents
import com.vigilant.core.data.repository.Dashboard
import com.vigilant.core.designsystem.component.ActionToast
import com.vigilant.core.designsystem.component.AppAvatar
import com.vigilant.core.designsystem.component.BannerCard
import com.vigilant.core.designsystem.component.ButtonTone
import com.vigilant.core.designsystem.component.FilterPill
import com.vigilant.core.designsystem.component.LineChart
import com.vigilant.core.designsystem.component.MetricTile
import com.vigilant.core.designsystem.component.RadioCard
import com.vigilant.core.designsystem.component.RadioDot
import com.vigilant.core.designsystem.component.VigilantBottomSheet
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.component.VigilantIconButton
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.designsystem.theme.VigilantTextStyles
import com.vigilant.core.model.AppKind
import com.vigilant.core.model.AppProcess
import com.vigilant.core.model.KillMode
import com.vigilant.core.model.ProcessFilter
import com.vigilant.core.model.ProcessSort
import com.vigilant.core.model.ThermalStatus

@Composable
fun ProcessesRoute(onOpenDetails: (String) -> Unit, onOpenConsumption: () -> Unit = {}, viewModel: ProcessesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val items = viewModel.items.collectAsLazyPagingItems()
    // Reload once each refresh lands: if the first write races the first page load, Room's
    // invalidation can be missed and the list would stay empty while the counter says otherwise.
    LaunchedEffect(state.lastRefreshMs) { if (state.lastRefreshMs > 0) items.refresh() }
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }
    ProcessesScreen(
        state = state,
        dashboard = dashboard,
        activeCount = summary.total,
        items = items,
        onRefresh = viewModel::refresh,
        onFilter = viewModel::setFilter,
        onToggleSort = viewModel::toggleSort,
        onOpenDetails = onOpenDetails,
        onAskKill = viewModel::askKill,
        onPickMode = viewModel::pickMode,
        onDismissSheet = viewModel::dismissSheet,
        onConfirmKill = viewModel::confirmKill,
        onUndo = viewModel::undo,
        onOpenConsumption = onOpenConsumption,
    )
}

@Composable
fun ProcessesScreen(
    state: ProcessesUiState,
    dashboard: Dashboard?,
    activeCount: Int,
    items: LazyPagingItems<AppProcess>,
    onRefresh: () -> Unit,
    onFilter: (ProcessFilter) -> Unit,
    onToggleSort: () -> Unit,
    onOpenDetails: (String) -> Unit,
    onAskKill: (AppProcess) -> Unit,
    onPickMode: (KillMode) -> Unit,
    onDismissSheet: () -> Unit,
    onConfirmKill: () -> Unit,
    onUndo: () -> Unit,
    onOpenConsumption: () -> Unit = {},
) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item(key = "header") {
                Header(
                    subtitle = Format.plural(activeCount, "app ativo", "apps ativos") +
                        if (state.refreshing) " · atualizando…" else " · atualizado agora",
                    onRefresh = onRefresh,
                )
            }
            item(key = "resources") { ResourcesCard(dashboard, Modifier.padding(horizontal = 16.dp)) }
            item(key = "consumption") { ConsumptionEntry(onOpenConsumption, Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)) }
            if (!state.hasUsageAccess) {
                item(key = "usage-banner") {
                    BannerCard(
                        title = "Permitir acesso ao uso",
                        hint = "Necessário para listar os apps em execução",
                        actionLabel = "Permitir",
                        onAction = { context.startActivity(SystemIntents.usageAccess()) },
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
                    )
                }
            }
            item(key = "filters") { FilterBar(state.filter, state.sort, onFilter, onToggleSort) }
            items(count = items.itemCount, key = items.itemKey { it.packageName }) { index ->
                items[index]?.let { process ->
                    ProcessRow(
                        process = process,
                        nowMs = state.lastRefreshMs,
                        onOpen = { onOpenDetails(process.packageName) },
                        onKill = { onAskKill(process) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            if (items.itemCount == 0 && state.hasUsageAccess && !state.refreshing) {
                item(key = "empty") {
                    Text(
                        "Nenhum app nesta categoria agora.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Vigilant.colors.textSecondary,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }
        }

        state.toast?.let {
            ActionToast(
                message = it.message,
                actionLabel = if (it.undoable) "Desfazer" else null,
                onAction = onUndo,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            )
        }
    }

    state.sheet?.let { sheet ->
        KillSheetContent(sheet, onPickMode, onDismissSheet, onConfirmKill)
    }
}

@Composable
private fun Header(subtitle: String, onRefresh: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Processos", style = MaterialTheme.typography.headlineMedium, color = Vigilant.colors.text)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Vigilant.colors.textSecondary)
        }
        VigilantIconButton(VigilantIcons.Refresh, "Atualizar lista", onRefresh)
    }
}

@Composable
private fun ResourcesCard(dashboard: Dashboard?, modifier: Modifier = Modifier) {
    val c = Vigilant.colors
    val snap = dashboard?.snapshot
    VigilantCard(modifier = modifier.fillMaxWidth(), radius = 16.dp, contentPadding = PaddingValues(16.dp), spacing = 14.dp) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("CPU · últimos 60 s", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Text(
                    snap?.cpu?.percent?.let { "${it.toInt()}%" } ?: "—",
                    style = VigilantTextStyles.MetricHero,
                    color = c.text,
                )
                snap?.cpu?.currentFreqMhz?.let {
                    Text("${snap.cpu.coreCount} núcleos · $it MHz", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                }
            }
            LineChart(
                values = dashboard?.cpuHistory.orEmpty(),
                color = c.accent,
                description = "Gráfico de uso de CPU nos últimos 60 segundos",
                modifier = Modifier.width(170.dp).height(44.dp),
            )
        }
        val mem = snap?.memory
        val storage = snap?.storage
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile(
                label = "RAM",
                value = mem?.let { "${Format.gigabytes(it.usedBytes)}/${Format.gigabytes(it.totalBytes)} GB" } ?: "—",
                progress = mem?.usedFraction ?: 0f,
                progressColor = if ((mem?.usedFraction ?: 0f) > 0.8f) c.danger else c.warning,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = "Armazenamento",
                value = storage?.let { "${Format.gigabytes(it.usedBytes)}/${Format.gigabytes(it.totalBytes)} GB" } ?: "—",
                progress = storage?.usedFraction ?: 0f,
                progressColor = if ((storage?.usedFraction ?: 0f) > 0.9f) c.danger else c.accent,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val battery = snap?.battery
            MetricTile(
                label = "Bateria",
                value = battery?.let { "${it.levelPercent}%" } ?: "—",
                footer = when {
                    battery == null -> null
                    battery.isCharging -> "Carregando"
                    else -> Format.signedPerHour(battery.drainPercentPerHour)
                },
                modifier = Modifier.weight(1f),
            )
            val status = snap?.thermal?.status ?: ThermalStatus.NORMAL
            MetricTile(
                label = "Temperatura",
                value = Format.celsius(snap?.thermal?.cpuTemperatureC),
                footer = status.label(),
                footerColor = when (status) {
                    ThermalStatus.NORMAL -> c.success
                    ThermalStatus.WARM -> c.warning
                    else -> c.danger
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ConsumptionEntry(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Vigilant.colors
    VigilantCard(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick),
        contentPadding = PaddingValues(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Temperatura e consumo dos apps", style = MaterialTheme.typography.titleSmall, color = c.text)
                Text("Gráfico do dia, quem mais esquenta, gasta CPU e RAM, e o peso do próprio Vigilant", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
            Icon(VigilantIcons.Chevron, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

private fun ThermalStatus.label() = when (this) {
    ThermalStatus.NORMAL -> "Normal"
    ThermalStatus.WARM -> "Morno"
    ThermalStatus.HOT -> "Quente"
    ThermalStatus.CRITICAL -> "Crítico"
}

@Composable
private fun FilterBar(filter: ProcessFilter, sort: ProcessSort, onFilter: (ProcessFilter) -> Unit, onToggleSort: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(ProcessFilter.ALL to "Todos", ProcessFilter.BACKGROUND to "Segundo plano", ProcessFilter.SYSTEM to "Sistema")
                .forEach { (value, label) -> FilterPill(label, filter == value, { onFilter(value) }) }
        }
        VigilantButton(
            text = when (sort) {
                ProcessSort.RECENT -> "Recente"
                ProcessSort.USAGE_TODAY -> "Uso"
                ProcessSort.CPU -> "CPU"
                ProcessSort.MEMORY -> "RAM"
            },
            onClick = onToggleSort,
            tone = ButtonTone.Outline,
            height = 36.dp,
            leading = VigilantIcons.Sort,
            modifier = Modifier.semantics { contentDescription = "Alternar ordenação" },
        )
    }
}

@Composable
private fun ProcessRow(process: AppProcess, nowMs: Long, onOpen: () -> Unit, onKill: () -> Unit, modifier: Modifier = Modifier) {
    val c = Vigilant.colors
    VigilantCard(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClickLabel = "Ver detalhes", onClick = onOpen),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppAvatar(process.label, process.packageName, muted = process.isSystem)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(process.label, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        process.kind.label() + " · " + if (process.kind == AppKind.FOREGROUND) "em uso" else Format.ago(nowMs, process.lastUsedAtMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.width(80.dp)) {
                    val (top, bottom) = metrics(process)
                    Text(top, style = VigilantTextStyles.MetricSmall, color = if (isHeavy(process)) c.warning else c.text, maxLines = 1)
                    Text(bottom, style = VigilantTextStyles.Mono, color = c.textSecondary, maxLines = 1)
                }
            }
            when {
                process.canKill -> VigilantIconButton(VigilantIcons.Power, "Encerrar ${process.label}", onKill, tone = ButtonTone.DangerSoft, iconSize = 18.dp)
                else -> Box(
                    Modifier.size(44.dp).semantics {
                        contentDescription = if (process.isSystem) "Processo do sistema protegido" else "Protegido pelas exceções"
                    },
                    contentAlignment = Alignment.Center,
                ) { Icon(VigilantIcons.Lock, null, tint = c.textSecondary, modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

private const val HEAVY_USE_MS = 2 * 60 * 60_000L
private const val HEAVY_CPU = 10f

/** With Shizuku: CPU over RAM (as in the design). Without: time in use today. */
private fun metrics(p: AppProcess): Pair<String, String> =
    if (p.cpuPercent != null || p.memoryBytes != null) {
        (p.cpuPercent?.let { Format.percent(it) + " CPU" } ?: "— CPU") to (p.memoryBytes?.let(Format::bytes) ?: "—")
    } else Format.compactDuration(p.foregroundTodayMs) to "hoje"

private fun isHeavy(p: AppProcess) =
    (p.cpuPercent ?: 0f) >= HEAVY_CPU || (p.cpuPercent == null && p.foregroundTodayMs > HEAVY_USE_MS)

private fun AppKind.label() = when (this) {
    AppKind.FOREGROUND -> "Primeiro plano"
    AppKind.BACKGROUND -> "Segundo plano"
    AppKind.SYSTEM -> "Sistema"
}

@Composable
private fun KillSheetContent(sheet: KillSheet, onPickMode: (KillMode) -> Unit, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val c = Vigilant.colors
    VigilantBottomSheet(onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Encerrar ${sheet.process.label}?", style = MaterialTheme.typography.titleLarge, color = c.text)
            Text(
                "Em uso hoje por ${Format.duration(sheet.process.foregroundTodayMs)}. Dados não salvos no app podem ser perdidos.",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                color = c.textSecondary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(KillMode.FORCE_STOP, "Encerrar o app", "Finaliza o processo em segundo plano e seus serviços"),
                Triple(KillMode.SERVICES_ONLY, "Só serviços em segundo plano", "O app continua aberto, sem sync nem push · requer Shizuku"),
            ).forEach { (mode, label, hint) ->
                RadioCard(selected = sheet.mode == mode, onClick = { onPickMode(mode) }, modifier = Modifier.fillMaxWidth()) {
                    RadioDot(sheet.mode == mode)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = c.text)
                        Text(hint, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            VigilantButton("Cancelar", onDismiss, tone = ButtonTone.Outline, modifier = Modifier.weight(1f))
            VigilantButton("Encerrar", onConfirm, tone = ButtonTone.Danger, modifier = Modifier.weight(1f))
        }
    }
}

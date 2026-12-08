package com.vigilant.feature.processes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.vigilant.core.designsystem.component.ActionToast
import com.vigilant.core.designsystem.component.AppAvatar
import com.vigilant.core.designsystem.component.AxisLabels
import com.vigilant.core.designsystem.component.Badge
import com.vigilant.core.designsystem.component.ButtonTone
import com.vigilant.core.designsystem.component.LineChart
import com.vigilant.core.designsystem.component.ProgressBar
import com.vigilant.core.designsystem.component.RowDivider
import com.vigilant.core.designsystem.component.SegmentedControl
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.component.VigilantIconButton
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.designsystem.theme.VigilantTextStyles
import com.vigilant.core.model.AppConsumption
import com.vigilant.core.model.ConsumptionMetric
import com.vigilant.core.model.ConsumptionWindow
import com.vigilant.core.model.TemperatureSeries
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConsumptionRoute(onBack: () -> Unit, onOpenDetails: (String) -> Unit, viewModel: ConsumptionViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val temperature by viewModel.temperature.collectAsStateWithLifecycle()
    val heatTotal by viewModel.heatTotal.collectAsStateWithLifecycle()
    val vigilant by viewModel.vigilant.collectAsStateWithLifecycle()
    val items = viewModel.ranking.collectAsLazyPagingItems()
    LifecycleResumeEffect(Unit) {
        viewModel.refreshPrivilege()
        onPauseOrDispose { }
    }
    LaunchedEffect(state.message) {
        if (state.message != null) {
            kotlinx.coroutines.delay(3_000)
            viewModel.consumeMessage()
        }
    }
    ConsumptionScreen(
        state = state,
        temperature = temperature,
        heatTotal = heatTotal,
        items = items,
        onBack = onBack,
        onMetric = viewModel::setMetric,
        onWindow = viewModel::setWindow,
        onToggle = viewModel::toggle,
        onFree = viewModel::free,
        onOpenDetails = onOpenDetails,
        onRestrict = viewModel::restrictSelected,
        onClearSelection = viewModel::clearSelection,
        vigilant = vigilant,
    )
}

@Composable
fun ConsumptionScreen(
    state: ConsumptionUiState,
    temperature: TemperatureSeries?,
    heatTotal: Float,
    items: LazyPagingItems<AppConsumption>,
    onBack: () -> Unit,
    onMetric: (ConsumptionMetric) -> Unit,
    onWindow: (ConsumptionWindow) -> Unit,
    onToggle: (AppConsumption) -> Unit,
    onFree: (AppConsumption) -> Unit,
    onOpenDetails: (String) -> Unit,
    onRestrict: () -> Unit,
    onClearSelection: () -> Unit,
    vigilant: com.vigilant.core.domain.VigilantReport? = null,
) {
    val c = Vigilant.colors
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            VigilantIconButton(VigilantIcons.Back, "Voltar para processos", onBack, tone = ButtonTone.Ghost, iconSize = 22.dp)
            Text("Temperatura e consumo", style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.padding(start = 8.dp))
        }
        Box(Modifier.weight(1f)) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "vigilant") { VigilantSelfCard(vigilant) }
                item(key = "temperature") { TemperatureCard(temperature) }
                item(key = "ranking-header") { RankingHeader(state, onMetric, onWindow) }
                if (!state.privileged) {
                    item(key = "shizuku") {
                        VigilantCard {
                            Text(
                                "Os rankings precisam do Shizuku (Ajustes › Permissões): sem ele o Android não mostra quanto cada app usa de CPU e RAM. O gráfico de temperatura funciona sem ele.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                            )
                        }
                    }
                }
                val top = items.itemCount.takeIf { it > 0 }?.let { items.peek(0) }?.let { score(it, state.metric) } ?: 0f
                items(count = items.itemCount, key = items.itemKey { it.packageName }) { index ->
                    items[index]?.let { app ->
                        RankingRow(
                            position = index + 1,
                            app = app,
                            metric = state.metric,
                            heatTotal = heatTotal,
                            topScore = top,
                            selected = app.packageName in state.selected,
                            onToggle = { onToggle(app) },
                            onFree = { onFree(app) },
                            onOpen = { onOpenDetails(app.packageName) },
                        )
                    }
                }
                if (items.itemCount == 0 && state.privileged) {
                    item(key = "empty") {
                        Text(
                            when (state.metric) {
                                ConsumptionMetric.HEAT -> "O celular não passou de 35 °C nesse período, ou ainda não houve leituras (uma a cada 30 min)."
                                else -> "Ainda não há leituras nesse período. O Vigilant lê o consumo dos apps a cada 30 min."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp),
                        )
                    }
                }
            }
            state.message?.let {
                ActionToast(it, actionLabel = null, onAction = {}, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
            }
        }
        if (state.selected.isNotEmpty()) {
            Column(Modifier.background(c.surface)) {
                RowDivider()
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp).navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VigilantButton("Limpar", onClearSelection, tone = ButtonTone.Outline, modifier = Modifier.weight(1f))
                    VigilantButton(
                        "Restringir " + Format.plural(state.selected.size, "app", "apps"),
                        onRestrict,
                        tone = ButtonTone.Danger,
                        modifier = Modifier.weight(2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun VigilantSelfCard(report: com.vigilant.core.domain.VigilantReport?) {
    val c = Vigilant.colors
    val hour = report?.lastHour
    val usage = hour ?: report?.lastDay
    VigilantCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("O próprio Vigilant", style = MaterialTheme.typography.bodyLarge, color = c.text, modifier = Modifier.weight(1f))
            usage?.let {
                when (it.weight) {
                    com.vigilant.core.model.VigilantWeight.LIGHT -> Badge("Leve", c.accent, c.successSurface)
                    com.vigilant.core.model.VigilantWeight.MODERATE -> Badge("Moderado", c.warning, c.warningSurface)
                    com.vigilant.core.model.VigilantWeight.HEAVY -> Badge("Pesado", c.danger, c.dangerSurface)
                }
            }
        }
        if (usage == null) {
            Text(
                "Medindo… o consumo aparece depois de duas leituras (1 min com o monitor ligado, ou até 30 min sem ele).",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
        } else {
            val period = if (hour != null) "na última hora" else "nas últimas 24 h"
            SelfLine("Processador", "${Format.percent(usage.cpuPercent)} do total $period · ${usage.cpuSecondsPerHour.toInt()} s por hora")
            SelfLine("RAM", "${Format.bytes(usage.memoryNowBytes)} agora · pico de ${Format.bytes(usage.memoryPeakBytes)}")
            SelfLine(
                "Shizuku",
                if (usage.shellCommands == 0L) "nenhum comando $period"
                else Format.plural(usage.shellCommands.toInt(), "comando", "comandos") + " $period · " + "%.1f s".format(usage.shellSeconds).replace('.', ','),
            )
        }
        report?.tips?.forEach { tip ->
            Text("Dica: $tip", style = MaterialTheme.typography.bodySmall, color = c.warning)
        }
        Text(
            "A bateria gasta por app fica em Configurações › Bateria › Uso da bateria.",
            style = MaterialTheme.typography.labelSmall,
            color = c.textSecondary,
        )
    }
}

@Composable
private fun SelfLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Vigilant.colors.textSecondary, modifier = Modifier.width(84.dp))
        Text(value, style = MaterialTheme.typography.labelMedium, color = Vigilant.colors.text, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun TemperatureCard(series: TemperatureSeries?) {
    val c = Vigilant.colors
    val time = remember { SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")) }
    VigilantCard {
        Text("Temperatura · últimas 24 h", style = MaterialTheme.typography.bodyLarge, color = c.text)
        if (series == null || series.points.isEmpty()) {
            Text(
                "Ainda sem leituras. O Vigilant anota a temperatura a cada 30 min, ou a cada minuto com o monitor ligado.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            return@VigilantCard
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Agora " + Format.celsius(series.currentC), style = MaterialTheme.typography.labelMedium, color = c.text)
            Text(
                "Máx " + Format.celsius(series.maxC) + (series.maxAtMs?.let { " às " + time.format(Date(it)) } ?: ""),
                style = MaterialTheme.typography.labelMedium,
                color = if ((series.maxC ?: 0f) >= 44f) c.danger else c.warning,
            )
            Text("Mín " + Format.celsius(series.minC), style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
        }
        if (series.points.size >= 2) {
            LineChart(
                values = series.points,
                color = c.warning,
                description = "Temperatura do celular nas últimas 24 horas, máxima de ${Format.celsius(series.maxC)}",
                min = 20f,
                max = 60f,
                gridLines = 3,
                modifier = Modifier.fillMaxWidth().height(96.dp),
            )
            AxisLabels(listOf("−24 h", "−18 h", "−12 h", "−6 h", "agora"))
        }
    }
}

@Composable
private fun RankingHeader(state: ConsumptionUiState, onMetric: (ConsumptionMetric) -> Unit, onWindow: (ConsumptionWindow) -> Unit) {
    val c = Vigilant.colors
    Column(Modifier.padding(top = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Apps que mais…", style = MaterialTheme.typography.titleMedium, color = c.text, modifier = Modifier.weight(1f))
            SegmentedControl(
                options = listOf(ConsumptionWindow.DAY to "24 h", ConsumptionWindow.WEEK to "7 dias"),
                selected = state.window,
                onSelect = onWindow,
            )
        }
        SegmentedControl(
            options = listOf(ConsumptionMetric.HEAT to "Esquentam", ConsumptionMetric.CPU to "CPU", ConsumptionMetric.MEMORY to "RAM"),
            selected = state.metric,
            onSelect = onMetric,
            fill = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            when (state.metric) {
                ConsumptionMetric.HEAT -> "Processador usado enquanto o celular estava acima de 35 °C, pesando mais quanto mais quente."
                ConsumptionMetric.CPU -> "Tempo total de processador, somando primeiro e segundo plano."
                ConsumptionMetric.MEMORY -> "Memória RAM ocupada em média enquanto o app estava aberto."
            } + " Marque os apps que quer restringir.",
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
        )
    }
}

@Composable
private fun RankingRow(
    position: Int,
    app: AppConsumption,
    metric: ConsumptionMetric,
    heatTotal: Float,
    topScore: Float,
    selected: Boolean,
    onToggle: () -> Unit,
    onFree: () -> Unit,
    onOpen: () -> Unit,
) {
    val c = Vigilant.colors
    val (value, detail) = describe(app, metric, heatTotal)
    VigilantCard(contentPadding = PaddingValues(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), spacing = 6.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (app.restricted) {
                VigilantIconButton(VigilantIcons.Lock, "Liberar ${app.label}", onFree, tone = ButtonTone.Ghost, iconSize = 18.dp)
            } else {
                SelectBox(selected, "Selecionar ${app.label}", onToggle)
            }
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClickLabel = "Ver detalhes", onClick = onOpen),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("$position", style = VigilantTextStyles.Mono, color = c.textSecondary, modifier = Modifier.width(18.dp))
                AppAvatar(app.label, app.packageName, size = 36.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(app.label, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (app.restricted) Badge("Restrito", c.warning, c.warningSurface)
                    }
                    Text(if (app.restricted) "Toque no cadeado para liberar" else detail, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(value, style = VigilantTextStyles.MetricSmall, color = c.text, maxLines = 1)
            }
        }
        ProgressBar(
            fraction = if (topScore > 0f) score(app, metric) / topScore else 0f,
            color = when (metric) {
                ConsumptionMetric.HEAT -> c.danger
                ConsumptionMetric.CPU -> c.accent
                ConsumptionMetric.MEMORY -> c.warning
            },
            modifier = Modifier.padding(start = 52.dp),
        )
    }
}

/** 44 dp touch target around a 22 dp box, announced as a checkbox. */
@Composable
private fun SelectBox(checked: Boolean, label: String, onToggle: () -> Unit) {
    val c = Vigilant.colors
    val shape = RoundedCornerShape(6.dp)
    Box(
        Modifier.size(44.dp).toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() }).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(22.dp).clip(shape).background(if (checked) c.accent else c.surface).border(1.5.dp, if (checked) c.accent else c.textSecondary, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(VigilantIcons.Check, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(16.dp))
        }
    }
}

private fun score(app: AppConsumption, metric: ConsumptionMetric): Float = when (metric) {
    ConsumptionMetric.HEAT -> app.heat
    ConsumptionMetric.CPU -> app.cpuMinutes
    ConsumptionMetric.MEMORY -> (app.averageMemoryBytes ?: 0L).toFloat()
}

/** Big number on the right + one line of context. */
private fun describe(app: AppConsumption, metric: ConsumptionMetric, heatTotal: Float): Pair<String, String> {
    val avgCpu = "${app.averageCpuPercent.toInt()}% de CPU em média"
    return when (metric) {
        ConsumptionMetric.HEAT -> {
            val share = if (heatTotal > 0f) (app.heat / heatTotal * 100).toInt() else 0
            "$share%" to "do aquecimento · $avgCpu"
        }
        ConsumptionMetric.CPU -> Format.duration((app.cpuMinutes * 60_000).toLong()) to "de processador · $avgCpu"
        ConsumptionMetric.MEMORY -> (app.averageMemoryBytes?.let(Format::bytes) ?: "—") to "de RAM em média"
    }
}

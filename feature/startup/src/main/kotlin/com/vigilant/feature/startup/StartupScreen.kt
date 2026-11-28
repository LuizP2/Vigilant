package com.vigilant.feature.startup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.vigilant.core.designsystem.component.AppAvatar
import com.vigilant.core.designsystem.component.Badge
import com.vigilant.core.designsystem.component.BannerCard
import com.vigilant.core.designsystem.component.FilterPill
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.component.VigilantSwitch
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.model.Impact
import com.vigilant.core.model.StartupEntry
import com.vigilant.core.model.StartupSummary
import com.vigilant.core.model.StartupTrigger
import kotlinx.serialization.Serializable

@Serializable data object StartupDestination

fun NavGraphBuilder.startupScreen() {
    composable<StartupDestination> { StartupRoute() }
}

@Composable
fun StartupRoute(viewModel: StartupViewModel = hiltViewModel()) {
    val trigger by viewModel.trigger.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val items = viewModel.items.collectAsLazyPagingItems()
    val refreshed by viewModel.refreshed.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(refreshed) { if (refreshed > 0) items.refresh() }
    StartupScreen(
        trigger = trigger,
        summary = summary,
        items = items,
        onTrigger = viewModel::setTrigger,
        onToggle = viewModel::toggle,
        onDisableHigh = viewModel::disableAllHighImpact,
    )
}

@Composable
fun StartupScreen(
    trigger: StartupTrigger,
    summary: StartupSummary,
    items: LazyPagingItems<StartupEntry>,
    onTrigger: (StartupTrigger) -> Unit,
    onToggle: (StartupEntry, Boolean) -> Unit,
    onDisableHigh: () -> Unit,
) {
    val c = Vigilant.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(key = "header") {
            Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 20.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Inicialização", style = MaterialTheme.typography.headlineMedium, color = c.text)
                Text("${summary.enabled} de ${summary.total} apps podem iniciar sozinhos", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
            }
        }
        item(key = "banner") {
            BannerCard(
                title = if (summary.highImpactEnabled > 0) "${summary.highImpactEnabled} apps de impacto alto ativos" else "Nenhum app de impacto alto ativo",
                hint = "Desativar pode acelerar o boot e poupar bateria",
                actionLabel = "Desativar",
                onAction = onDisableHigh,
                leading = { Icon(VigilantIcons.Bolt, null, tint = c.accent, modifier = Modifier.size(22.dp)) },
            )
        }
        item(key = "tabs") {
            Row(Modifier.padding(top = 10.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterPill("Ao ligar o aparelho", trigger == StartupTrigger.BOOT, { onTrigger(StartupTrigger.BOOT) })
                FilterPill("Despertam sozinhos", trigger == StartupTrigger.WAKE, { onTrigger(StartupTrigger.WAKE) })
            }
        }
        items(count = items.itemCount, key = items.itemKey { it.packageName }) { index ->
            items[index]?.let { entry -> StartupRow(entry, onToggle) }
        }
        item(key = "footnote") {
            Text(
                "Sem root, o Android não permite remover o gatilho de outro app. O Vigilant encerra os apps desativados logo após eles iniciarem.",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun StartupRow(entry: StartupEntry, onToggle: (StartupEntry, Boolean) -> Unit) {
    val c = Vigilant.colors
    val (fg, bg, label) = when (entry.impact) {
        Impact.HIGH -> Triple(c.danger, c.dangerSurface, "Impacto alto")
        Impact.MEDIUM -> Triple(c.warning, c.warningSurface, "Impacto médio")
        Impact.LOW -> Triple(c.success, c.successSurface, "Impacto baixo")
    }
    VigilantCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppAvatar(entry.label, entry.packageName)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry.label, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Badge(label, fg, bg)
                    Text(entry.triggerSummary, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            VigilantSwitch(entry.enabled, { onToggle(entry, it) }, "Inicialização automática de ${entry.label}")
        }
    }
}


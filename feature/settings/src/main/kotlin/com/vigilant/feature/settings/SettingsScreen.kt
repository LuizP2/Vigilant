package com.vigilant.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.vigilant.core.common.SystemIntents
import com.vigilant.core.designsystem.component.AppPickerSheet
import com.vigilant.core.designsystem.component.DashedAddChip
import com.vigilant.core.designsystem.component.RadioCard
import com.vigilant.core.designsystem.component.RemovableChip
import com.vigilant.core.designsystem.component.RowDivider
import com.vigilant.core.designsystem.component.SectionHeader
import com.vigilant.core.designsystem.component.SegmentedControl
import com.vigilant.core.designsystem.component.SettingRow
import com.vigilant.core.designsystem.component.Stepper
import com.vigilant.core.designsystem.component.VigilantBottomSheet
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.component.VigilantListCard
import com.vigilant.core.designsystem.component.VigilantSwitch
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.AppTheme
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.PermissionsStatus
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.UsageProfile
import com.vigilant.core.model.UserSettings
import kotlinx.serialization.Serializable

@Serializable data object SettingsDestination

fun NavGraphBuilder.settingsScreen() {
    composable<SettingsDestination> { SettingsRoute() }
}

@Composable
fun SettingsRoute(viewModel: SettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val update by viewModel.updateState.collectAsStateWithLifecycle()
    val tweaks by viewModel.tweaks.collectAsStateWithLifecycle()
    val batterySaver by viewModel.batterySaver.collectAsStateWithLifecycle()
    val dns by viewModel.dns.collectAsStateWithLifecycle()
    val dnsMessage by viewModel.dnsMessage.collectAsStateWithLifecycle()
    var picker by rememberSaveable { mutableStateOf(false) }
    var shizukuGuide by rememberSaveable { mutableStateOf(false) }
    val openShizukuDownload = { context.startActivity(SystemIntents.url(SystemIntents.SHIZUKU_DOWNLOAD)) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.refreshPermissions() }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose { }
    }

    val requestNotifications = {
        if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else context.startActivity(SystemIntents.notifications(context.packageName))
    }

    SettingsScreen(
        settings = settings,
        permissions = permissions,
        exceptions = viewModel.exceptions.collectAsLazyPagingItems(),
        onProfile = viewModel::setProfile,
        onAutomation = { automation, enabled ->
            when {
                enabled && automation == Automation.FLOATING_MONITOR && !permissions.overlay ->
                    context.startActivity(SystemIntents.overlay(context.packageName))
                enabled && automation in NOTIFYING && !permissions.notifications -> requestNotifications()
            }
            viewModel.setAutomation(automation, enabled)
        },
        onLimit = viewModel::setLimit,
        onCpuStep = viewModel::stepCpuAlert,
        onRemoveException = viewModel::removeException,
        onAddException = { picker = true },
        onUsageAccess = { context.startActivity(SystemIntents.usageAccess()) },
        onNotifications = requestNotifications,
        onOverlay = { context.startActivity(SystemIntents.overlay(context.packageName)) },
        onDoNotDisturb = { context.startActivity(SystemIntents.doNotDisturbAccess()) },
        onTheme = viewModel::setTheme,
        overlay = {
            OverlayCard(
                metrics = settings.overlayMetrics,
                position = settings.overlayPosition,
                onMetric = viewModel::setOverlayMetric,
                onPosition = viewModel::setOverlayPosition,
            )
        },
        shizuku = {
            ShizukuRow(
                status = permissions.privileged,
                onInstall = openShizukuDownload,
                onOpen = { context.packageManager.getLaunchIntentForPackage(SystemIntents.SHIZUKU_PACKAGE)?.let(context::startActivity) },
                onAuthorize = viewModel::requestShizuku,
                onInfo = { shizukuGuide = true },
            )
        },
        nativeModes = {
            NativeModesCard(
                batterySaver = batterySaver,
                granted = permissions.privileged == PrivilegeStatus.GRANTED,
                onBatterySaver = { on ->
                    viewModel.setBatterySaver(on) { runCatching { context.startActivity(SystemIntents.batterySaver()) } }
                },
            )
        },
        network = {
            AdBlockDnsCard(
                state = dns,
                message = dnsMessage,
                onApply = viewModel::applyDns,
                onRevert = viewModel::revertDns,
                onCopy = { host ->
                    context.getSystemService(android.content.ClipboardManager::class.java)
                        ?.setPrimaryClip(android.content.ClipData.newPlainText("DNS", host))
                    viewModel.showDnsMessage("Endereço copiado: $host")
                },
                onOpenNetworkSettings = { runCatching { context.startActivity(SystemIntents.network()) } },
            )
        },
        advanced = {
            AdvancedCard(
                granted = permissions.privileged == PrivilegeStatus.GRANTED,
                deepDozeOnLock = settings.deepDozeOnLock,
                tweaks = tweaks,
                onDeepDoze = viewModel::setDeepDoze,
                onFreezer = viewModel::setCachedAppsFreezer,
                onAnimationScale = viewModel::setAnimationScale,
            )
        },
        updates = {
            UpdatesCard(
                currentVersion = viewModel.currentVersion,
                state = update,
                autoCheck = settings.autoUpdateCheck,
                onAutoCheck = viewModel::setAutoUpdate,
                onCheck = viewModel::checkUpdate,
                onDownload = viewModel::downloadUpdate,
                onInstall = { viewModel.installStep()?.let(context::startActivity) },
            )
        },
    )

    if (shizukuGuide) {
        ShizukuGuideSheet(
            status = permissions.privileged,
            onInstall = openShizukuDownload,
            onDeveloperOptions = { runCatching { context.startActivity(SystemIntents.developerOptions()) } },
            onDismiss = { shizukuGuide = false },
        )
    }

    if (picker) {
        AppPickerSheet(
            title = "Adicionar às exceções",
            apps = viewModel.pickable.collectAsLazyPagingItems(),
            onPick = { viewModel.addException(it); picker = false },
            onDismiss = { picker = false },
        )
    }
}

private val NOTIFYING = setOf(Automation.DAILY_SUMMARY, Automation.WEEKLY_CLEANUP, Automation.KILL_ON_LOCK)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    permissions: PermissionsStatus,
    exceptions: LazyPagingItems<InstalledApp>,
    onProfile: (UsageProfile) -> Unit,
    onAutomation: (Automation, Boolean) -> Unit,
    onLimit: (BackgroundLimit) -> Unit,
    onCpuStep: (Int) -> Unit,
    onRemoveException: (InstalledApp) -> Unit,
    onAddException: () -> Unit,
    onUsageAccess: () -> Unit,
    onNotifications: () -> Unit,
    onOverlay: () -> Unit,
    onDoNotDisturb: () -> Unit = {},
    onTheme: (AppTheme) -> Unit = {},
    overlay: @Composable () -> Unit = {},
    shizuku: @Composable () -> Unit = {},
    nativeModes: @Composable () -> Unit = {},
    network: @Composable () -> Unit = {},
    advanced: @Composable () -> Unit = {},
    updates: @Composable () -> Unit = {},
) {
    val c = Vigilant.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column(Modifier.padding(start = 4.dp, top = 20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Ajustes", style = MaterialTheme.typography.headlineMedium, color = c.text)
                Text("Automação e qualidade de vida", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
            }
        }
        item {
            Section("Aparência") { ThemePicker(settings.theme, onTheme) }
        }
        item {
            Section("Perfil de uso") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple(UsageProfile.ECONOMY, "Economia", "Mais bateria"),
                        Triple(UsageProfile.BALANCED, "Equilíbrio", "Padrão"),
                        Triple(UsageProfile.PERFORMANCE, "Desempenho", "Tempo real"),
                    ).forEach { (p, label, hint) ->
                        RadioCard(selected = settings.profile == p, onClick = { onProfile(p) }, modifier = Modifier.weight(1f)) {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(label, style = MaterialTheme.typography.bodyLarge, color = c.text, maxLines = 1)
                                Text(hint, style = MaterialTheme.typography.labelSmall, color = c.textSecondary, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
        item {
            Section("Modos do Android") { nativeModes() }
        }
        item {
            Section("Rede") { network() }
        }
        item {
            Section("Automação") {
                VigilantListCard {
                    val rows = listOf(
                        Triple(Automation.KILL_ON_LOCK, "Encerrar ao bloquear a tela", "Fecha apps em segundo plano após 5 min bloqueado") to settings.killOnScreenLock,
                        Triple(Automation.WEEKLY_CLEANUP, "Limpeza semanal", "Encerra apps em cache uma vez por semana, com o aparelho carregando") to settings.weeklyCleanup,
                        Triple(Automation.FLOATING_MONITOR, "Monitor flutuante", "Mostra CPU, RAM e temperatura sobre outros apps") to settings.floatingMonitor,
                        Triple(Automation.DAILY_SUMMARY, "Resumo diário", "Notificação com os apps mais usados e o estado do aparelho") to settings.dailySummary,
                    )
                    rows.forEachIndexed { i, (meta, checked) ->
                        if (i > 0) RowDivider()
                        SettingRow(meta.second, meta.third) { VigilantSwitch(checked, { onAutomation(meta.first, it) }, meta.second) }
                    }
                }
            }
        }
        item {
            Section("Monitor flutuante") { overlay() }
        }
        item {
            Section("Limites") {
                VigilantCard(spacing = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Processos em segundo plano", style = MaterialTheme.typography.bodyLarge, color = c.text)
                            Text("Quantos apps podem ficar em cache; o excedente é encerrado", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        SegmentedControl(
                            options = listOf(BackgroundLimit.DEFAULT to "Padrão", BackgroundLimit.FOUR to "4", BackgroundLimit.TWO to "2", BackgroundLimit.NONE to "Nenhum"),
                            selected = settings.backgroundLimit,
                            onSelect = onLimit,
                            itemHeight = 36.dp,
                            fill = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Alertar uso alto de CPU", style = MaterialTheme.typography.bodyLarge, color = c.text)
                            Text("Aparelho acima disso por 2 min", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        }
                        Stepper(
                            value = "${settings.cpuAlertPercent}%",
                            onDecrement = { onCpuStep(-1) },
                            onIncrement = { onCpuStep(+1) },
                            decrementLabel = "Diminuir limite de CPU",
                            incrementLabel = "Aumentar limite de CPU",
                        )
                    }
                }
            }
        }
        item {
            Section("Nunca encerrar") {
                VigilantCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (i in 0 until exceptions.itemCount) {
                            val app = exceptions[i] ?: continue
                            RemovableChip(app.label, "Remover ${app.label} das exceções") { onRemoveException(app) }
                        }
                        DashedAddChip("+ Adicionar app", onAddException)
                    }
                }
            }
        }
        item {
            Section("Otimizações avançadas (Shizuku)") { advanced() }
        }
        item {
            Section("Atualizações") { updates() }
        }
        item {
            Section("Permissões do Vigilant") {
                VigilantListCard {
                    PermissionRow("Acesso ao uso", "Ler apps em execução e consumo por app", permissions.usageAccess, onUsageAccess)
                    RowDivider()
                    PermissionRow("Notificações", "Alertas de CPU e resumos", permissions.notifications, onNotifications)
                    RowDivider()
                    PermissionRow("Sobrepor a outros apps", "Necessário para o monitor flutuante", permissions.overlay, onOverlay)
                    RowDivider()
                    PermissionRow("Não perturbe", "Usado pelos modos Jogo, Foto e Foco", permissions.doNotDisturb, onDoNotDisturb)
                    RowDivider()
                    shizuku()
                }
            }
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
private fun PermissionRow(title: String, hint: String, granted: Boolean, onGrant: (() -> Unit)?) {
    val c = Vigilant.colors
    SettingRow(
        title = title,
        hint = hint,
        leading = {
            Icon(
                if (granted) VigilantIcons.Check else VigilantIcons.Alert,
                contentDescription = if (granted) "Concedida" else "Pendente",
                tint = if (granted) c.accent else c.warning,
                modifier = Modifier.size(20.dp),
            )
        },
    ) {
        if (!granted && onGrant != null) VigilantButton("Conceder", onGrant, height = 36.dp)
    }
}

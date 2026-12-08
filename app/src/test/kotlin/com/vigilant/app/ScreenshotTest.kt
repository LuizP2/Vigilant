package com.vigilant.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.github.takahirom.roborazzi.captureRoboImage
import com.vigilant.core.data.repository.Dashboard
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.designsystem.theme.VigilantTheme
import com.vigilant.core.model.AppComponent
import com.vigilant.core.model.AppDetails
import com.vigilant.core.model.AppKind
import com.vigilant.core.model.AppTheme
import com.vigilant.core.model.AppProcess
import com.vigilant.core.model.AppRule
import com.vigilant.core.model.AppStorage
import com.vigilant.core.model.BatteryState
import com.vigilant.core.model.CpuUsage
import com.vigilant.core.model.DeviceSnapshot
import com.vigilant.core.model.Impact
import com.vigilant.core.model.InstalledApp
import com.vigilant.core.model.MemoryUsage
import com.vigilant.core.model.MetricSample
import com.vigilant.core.model.PermissionsStatus
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.StartupEntry
import com.vigilant.core.model.StartupSummary
import com.vigilant.core.model.StartupTrigger
import com.vigilant.core.model.StorageUsage
import com.vigilant.core.model.ThermalState
import com.vigilant.core.model.ThermalStatus
import com.vigilant.core.model.UsageBucket
import com.vigilant.core.model.UserSettings
import com.vigilant.feature.details.DetailsScreen
import com.vigilant.feature.details.DetailsUiState
import com.vigilant.feature.processes.ProcessesScreen
import com.vigilant.feature.processes.ConsumptionScreen
import com.vigilant.feature.processes.ProcessesUiState
import com.vigilant.feature.processes.Toast
import com.vigilant.feature.settings.SettingsScreen
import com.vigilant.feature.settings.ShizukuGuide
import com.vigilant.feature.settings.OverlayCard
import com.vigilant.feature.storage.StorageScreen
import com.vigilant.feature.storage.StorageTab
import com.vigilant.core.model.StorageEntry
import com.vigilant.core.model.StorageScanState
import com.vigilant.core.model.StorageScanSummary
import com.vigilant.app.navigation.BottomBar
import com.vigilant.app.navigation.TopLevelDestination
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import com.vigilant.feature.presets.EditorState
import com.vigilant.feature.presets.PresetEditorScreen
import com.vigilant.feature.presets.PresetsScreen
import com.vigilant.feature.presets.PresetsUiState
import com.vigilant.core.model.ActiveMode
import com.vigilant.core.model.DefaultPresets
import com.vigilant.core.model.LaunchTarget
import com.vigilant.core.model.Preset
import com.vigilant.core.model.PresetIcon
import com.vigilant.feature.startup.StartupScreen
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Visual regression for every screen, fed with deterministic fake data (no device needed). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private val now = 1_800_000_000_000L
    private val gb = 1024L * 1024 * 1024

    private fun shot(name: String, theme: AppTheme = AppTheme.VERDE, content: @Composable () -> Unit) {
        compose.setContent {
            VigilantTheme(theme) { Box(Modifier.fillMaxSize().background(Vigilant.colors.background)) { content() } }
        }
        compose.onRoot().captureRoboImage("screenshots/$name.png")
    }

    private val dashboard = Dashboard(
        snapshot = DeviceSnapshot(
            timestampMs = now,
            cpu = CpuUsage(42f, 8, currentFreqMhz = 1804),
            memory = MemoryUsage(8 * gb, (2.9 * gb).toLong(), lowMemory = false),
            battery = BatteryState(67, false, 31f, drainPercentPerHour = 11f),
            thermal = ThermalState(38f, ThermalStatus.NORMAL),
            storage = StorageUsage(128 * gb, 41 * gb),
        ),
        cpuHistory = listOf(30, 34, 28, 46, 40, 58, 44, 50, 36, 54, 48, 62, 56).map(Int::toFloat),
        isLive = true,
    )

    private fun proc(pkg: String, label: String, kind: AppKind, agoMin: Long, todayMin: Long, neverKill: Boolean = false) =
        AppProcess(pkg, label, kind, now - agoMin * 60_000, todayMin * 60_000, 0, AppRule(pkg, neverKill = neverKill))

    @Test fun processes() = processesIn(AppTheme.VERDE, "processes")
    @Test fun processesRoxo() = processesIn(AppTheme.ROXO, "theme-roxo")
    @Test fun processesClaro() = processesIn(AppTheme.CLARO, "theme-claro")
    @Test fun processesAmbar() = processesIn(AppTheme.AMBAR, "theme-ambar")

    @Test fun processesWithShizuku() = shot("processes-shizuku") {
        val items = flowOf(
            PagingData.from(
                listOf(
                    proc("com.android.chrome", "Chrome", AppKind.FOREGROUND, 0, 74).copy(cpuPercent = 14.2f, memoryBytes = 688L shl 20),
                    proc("com.instagram.android", "Instagram", AppKind.BACKGROUND, 12, 134).copy(cpuPercent = 9.4f, memoryBytes = 412L shl 20),
                    proc("com.zhiliaoapp.musically", "TikTok", AppKind.BACKGROUND, 40, 52).copy(cpuPercent = 7.3f, memoryBytes = 529L shl 20),
                    proc("com.spotify.music", "Spotify", AppKind.BACKGROUND, 5, 18).copy(cpuPercent = 5.8f, memoryBytes = 301L shl 20),
                    proc("com.google.android.gms", "Google Play Services", AppKind.SYSTEM, 1, 0).copy(cpuPercent = 3.6f, memoryBytes = 344L shl 20),
                ),
            ),
        ).collectAsLazyPagingItems()
        ProcessesScreen(
            state = ProcessesUiState(lastRefreshMs = now, sort = com.vigilant.core.model.ProcessSort.CPU, privileged = true),
            dashboard = dashboard, activeCount = 37, items = items,
            onRefresh = {}, onFilter = {}, onToggleSort = {}, onOpenDetails = {}, onAskKill = {},
            onPickMode = {}, onDismissSheet = {}, onConfirmKill = {}, onUndo = {},
        )
    }

    private fun processesIn(theme: AppTheme, name: String) = shot(name, theme) {
        val items = flowOf(
            PagingData.from(
                listOf(
                    proc("com.android.chrome", "Chrome", AppKind.FOREGROUND, 0, 74),
                    proc("com.instagram.android", "Instagram", AppKind.BACKGROUND, 12, 134),
                    proc("com.zhiliaoapp.musically", "TikTok", AppKind.BACKGROUND, 40, 52),
                    proc("com.spotify.music", "Spotify", AppKind.BACKGROUND, 5, 18),
                    proc("com.google.android.gms", "Google Play Services", AppKind.SYSTEM, 1, 0),
                    proc("com.whatsapp", "WhatsApp", AppKind.BACKGROUND, 3, 41, neverKill = true),
                ),
            ),
        ).collectAsLazyPagingItems()
        ProcessesScreen(
            state = ProcessesUiState(lastRefreshMs = now, toast = Toast("Encerrando TikTok…", undoable = true)),
            dashboard = dashboard, activeCount = 37, items = items,
            onRefresh = {}, onFilter = {}, onToggleSort = {}, onOpenDetails = {}, onAskKill = {},
            onPickMode = {}, onDismissSheet = {}, onConfirmKill = {}, onUndo = {},
        )
    }

    @Test fun details() = shot("details") {
        DetailsScreen(
            details = AppDetails(
                packageName = "com.instagram.android", label = "Instagram", kind = AppKind.BACKGROUND,
                versionName = "312.0.0.32", uid = 10214, targetSdk = 34,
                installedAtMs = now - 200L * 86_400_000, updatedAtMs = now - 3L * 86_400_000,
                lastUsedAtMs = System.currentTimeMillis() - 134 * 60_000, foregroundTodayMs = 134 * 60_000,
                storage = AppStorage(310L shl 20, 540L shl 20, 186L shl 20), networkLastHourBytes = 18L shl 20,
                services = listOf("FbnsService", "MediaUploadService", "SyncAdapterService", "JobSchedulerService", "PushService")
                    .map { AppComponent("com.instagram.$it", exported = it == "FbnsService") },
                bootReceivers = 2, rule = AppRule("com.instagram.android", restrictBackground = true),
            ),
            history = listOf(62, 58, 66, 40, 52, 70, 64, 30, 46, 72, 68, 60, 38, 56, 50, 62)
                .mapIndexed { i, v -> MetricSample(now + i * 60_000L, 100f - v, 0.6f, 38f, 67) },
            state = DetailsUiState(usage = (0 until 7).map { UsageBucket(now - (6 - it) * 86_400_000L, (40L + it * 13) * 60_000) }),
            onBack = {}, onMetric = {}, onRestrict = {}, onNeverKill = {}, onForceStop = {}, onOpenSystem = {},
        )
    }

    @Test fun consumption() = shot("consumption") {
        fun app(pkg: String, label: String, cpuMin: Float, avgCpu: Float, mem: Long, heat: Float, restricted: Boolean = false) =
            com.vigilant.core.model.AppConsumption(pkg, label, cpuMin, avgCpu, mem shl 20, heat, restricted, neverKill = false)
        val items = flowOf(
            PagingData.from(
                listOf(
                    app("com.zhiliaoapp.musically", "TikTok", 96f, 18f, 529, 4_100f),
                    app("com.instagram.android", "Instagram", 61f, 9f, 412, 2_300f),
                    app("com.facebook.katana", "Facebook", 22f, 6f, 380, 900f, restricted = true),
                    app("com.whatsapp", "WhatsApp", 14f, 2f, 240, 450f),
                    app("com.spotify.music", "Spotify", 9f, 3f, 301, 250f),
                ),
            ),
        ).collectAsLazyPagingItems()
        val temps = listOf(33, 33, 34, 35, 34, 33, 32, 32, 33, 36, 38, 41, 44, 43, 40, 38, 37, 36, 37, 39, 42, 40, 37, 36)
        ConsumptionScreen(
            state = com.vigilant.feature.processes.ConsumptionUiState(
                privileged = true,
                selected = mapOf("com.zhiliaoapp.musically" to "TikTok", "com.instagram.android" to "Instagram"),
            ),
            temperature = com.vigilant.core.model.TemperatureSeries(
                points = temps.map(Int::toFloat), currentC = 36f, maxC = 44f, maxAtMs = null, minC = 32f,
            ),
            heatTotal = 8_000f,
            items = items,
            onBack = {}, onMetric = {}, onWindow = {}, onToggle = {}, onFree = {}, onOpenDetails = {},
            onRestrict = {}, onClearSelection = {},
            vigilant = com.vigilant.core.domain.VigilantReport(
                lastHour = com.vigilant.core.model.VigilantUsage(
                    cpuSeconds = 22f, cpuPercent = 0.08f, cpuSecondsPerHour = 22f,
                    memoryNowBytes = 96L shl 20, memoryPeakBytes = 131L shl 20,
                    shellCommands = 4, shellSeconds = 0.6f, windowMs = 3_600_000L,
                    weight = com.vigilant.core.model.VigilantWeight.LIGHT,
                ),
                lastDay = null,
                tips = listOf("Modos automáticos por app: o Vigilant confere o app aberto a cada 2 s com a tela ligada."),
            ),
        )
    }

    @Test fun adBlockDns() = shot("adblock-dns") {
        Box(Modifier.padding(16.dp)) {
            com.vigilant.feature.settings.AdBlockDnsCard(
                state = com.vigilant.core.domain.DnsState(
                    current = com.vigilant.core.model.PrivateDns.hostname("dns.adguard-dns.com"),
                    backup = com.vigilant.core.model.PrivateDns.Automatic,
                    granted = true,
                ),
                message = "DNS aplicado. Anúncios desses endereços deixam de carregar",
                onApply = {}, onRevert = {}, onCopy = {}, onOpenNetworkSettings = {},
            )
        }
    }

    @Test fun startup() = shot("startup") {
        fun e(pkg: String, label: String, impact: Impact, trig: String, blocked: Boolean = false) =
            StartupEntry(pkg, label, StartupTrigger.BOOT, trig, 1, impact, blocked)
        val items = flowOf(
            PagingData.from(
                listOf(
                    e("tt", "TikTok", Impact.HIGH, "Ao ligar · 3 receivers"),
                    e("ig", "Instagram", Impact.HIGH, "Ao ligar · push"),
                    e("fb", "Facebook", Impact.HIGH, "Ao ligar · 4 receivers"),
                    e("wa", "WhatsApp", Impact.MEDIUM, "Ao ligar · mensagens"),
                    e("sp", "Spotify", Impact.MEDIUM, "Ao ligar · mídia"),
                    e("mf", "Mi Fitness", Impact.LOW, "Ao ligar · Bluetooth"),
                    e("gm", "Gmail", Impact.LOW, "Ao ligar · sync", blocked = true),
                ),
            ),
        ).collectAsLazyPagingItems()
        StartupScreen(StartupTrigger.BOOT, StartupSummary(11, 10, 3), items, {}, { _, _ -> }, {})
    }

    @Test fun settings() = shot("settings", AppTheme.CIANO) {
        val exceptions = flowOf(
            PagingData.from(listOf("WhatsApp", "Spotify", "Mi Fitness").map { InstalledApp(it, it, false) }),
        ).collectAsLazyPagingItems()
        SettingsScreen(
            settings = UserSettings(
                killOnScreenLock = true, floatingMonitor = true, theme = AppTheme.CIANO,
                overlayMetrics = setOf(com.vigilant.core.model.OverlayMetric.CPU, com.vigilant.core.model.OverlayMetric.FPS, com.vigilant.core.model.OverlayMetric.BATTERY),
                overlayPosition = com.vigilant.core.model.OverlayPosition.BOTTOM_START,
            ),
            permissions = PermissionsStatus(usageAccess = true, notifications = true, overlay = false, privileged = PrivilegeStatus.UNAVAILABLE),
            exceptions = exceptions,
            onProfile = {}, onAutomation = { _, _ -> }, onLimit = {}, onCpuStep = {}, onRemoveException = {},
            onAddException = {}, onUsageAccess = {}, onNotifications = {}, onOverlay = {},
            nativeModes = { com.vigilant.feature.settings.NativeModesCard(batterySaver = true, granted = false, onBatterySaver = {}) },
        )
    }

    @Test fun presets() = shot("presets") {
        val list = DefaultPresets.All.mapIndexed { i, p -> p.copy(id = i + 1L) } +
            Preset(id = 9, name = "Treino", icon = PresetIcon.MUSIC, idleMinutes = 10, keepApps = listOf(InstalledApp("sp", "Spotify", false)), launch = LaunchTarget.App("mf", "Mi Fitness"))
        PresetsScreen(
            state = PresetsUiState(idleMinutes = 10),
            active = ActiveMode(1, "Jogo", UserSettings(), null),
            eligible = 7,
            presets = flowOf(PagingData.from(list)).collectAsLazyPagingItems(),
            onIdle = {}, onClean = {}, onApply = {}, onDeactivate = {}, onEdit = {}, onDismissMessage = {},
        )
    }

    @Test @Config(qualifiers = "w390dp-h1900dp-xxhdpi")
    fun presetEditor() = shot("preset-editor") {
        PresetEditorScreen(
            state = EditorState(
                draft = Preset(
                    id = 9, name = "Treino", icon = PresetIcon.MUSIC, idleMinutes = 10, doNotDisturb = true,
                    keepApps = listOf(InstalledApp("sp", "Spotify", false), InstalledApp("wa", "WhatsApp", false)),
                    launch = LaunchTarget.App("mf", "Mi Fitness"),
                    triggerApps = listOf(InstalledApp("com.strava", "Strava", false)),
                    pauseSync = true, animationScale = 0.5f,
                ),
                loading = false, isNew = false,
            ),
            onBack = {}, onEdit = {}, onRemoveKeep = {}, onAddKeep = {}, onPickLaunchApp = {}, onSave = {}, onDelete = {},
        )
    }

    private val root = "/storage/emulated/0"
    private fun entry(rel: String, gb: Double, files: Int, ageDays: Long, dir: Boolean = true) = StorageEntry(
        path = "$root/$rel", parentPath = "$root/" + rel.substringBeforeLast('/', ""), name = rel.substringAfterLast('/'),
        isDirectory = dir, sizeBytes = (gb * gb_).toLong(), fileCount = files, lastModifiedMs = now - ageDays * 86_400_000L,
    )
    private val gb_ = 1024.0 * 1024 * 1024
    private val storageSummary = StorageScanSummary(root, (61.4 * gb_).toLong(), 142_300, 9_800, 2, now - 3 * 3_600_000L, 18_000)

    @Test fun storageRoot() = shot("storage") {
        val folders = listOf(
            entry("Download", 21.7, 312, 2), entry("DCIM", 18.2, 9_870, 1), entry("WhatsApp", 9.6, 24_100, 0),
            entry("Android", 6.3, 98_000, 5), entry("Movies", 3.1, 12, 400), entry("Music", 1.4, 830, 60),
        )
        StorageScreen(
            isRoot = true, nowMs = now, hasAccess = true,
            volume = StorageUsage(128 * gb, 41 * gb), scanState = StorageScanState.Done(storageSummary), summary = storageSummary,
            folder = null, tab = StorageTab.FOLDERS,
            children = flowOf(PagingData.from(folders)).collectAsLazyPagingItems(),
            largest = flowOf(PagingData.empty<StorageEntry>()).collectAsLazyPagingItems(),
            onTab = {}, onScan = {}, onOpenFolder = {}, onBack = {}, onGrant = {},
        )
    }

    @Test fun storageFolder() = shot("storage-folder") {
        val download = entry("Download", 21.7, 312, 2)
        val items = listOf(
            entry("Download/filme-2023.mkv", 14.8, 1, 820, dir = false), entry("Download/Telegram", 4.1, 288, 3),
            entry("Download/backup-whatsapp.zip", 2.2, 1, 410, dir = false), entry("Download/boletos", 0.4, 21, 12),
            entry("Download/setup.apk", 0.2, 1, 90, dir = false),
        )
        StorageScreen(
            isRoot = false, nowMs = now, hasAccess = true, volume = null,
            scanState = StorageScanState.Done(storageSummary), summary = storageSummary, folder = download, tab = StorageTab.FOLDERS,
            children = flowOf(PagingData.from(items)).collectAsLazyPagingItems(),
            largest = flowOf(PagingData.empty<StorageEntry>()).collectAsLazyPagingItems(),
            onTab = {}, onScan = {}, onOpenFolder = {}, onBack = {}, onGrant = {},
        )
    }

    @Test fun bottomBar() = shot("bottom-bar") {
        Column { Spacer(Modifier.weight(1f)); BottomBar(TopLevelDestination.STORAGE) {} }
    }

    @Test @Config(qualifiers = "w390dp-h1700dp-xxhdpi")
    fun shizukuGuide() = shot("shizuku-guide") {
        Column(Modifier.padding(20.dp)) {
            ShizukuGuide(status = PrivilegeStatus.NOT_RUNNING, onInstall = {}, onDeveloperOptions = {}, onDone = {})
        }
    }

    @Test fun overlaySettings() = shot("overlay-settings") {
        Column(Modifier.padding(16.dp)) {
            OverlayCard(
                metrics = setOf(com.vigilant.core.model.OverlayMetric.CPU, com.vigilant.core.model.OverlayMetric.TEMPERATURE, com.vigilant.core.model.OverlayMetric.FPS),
                position = com.vigilant.core.model.OverlayPosition.BOTTOM_START,
                onMetric = { _, _ -> }, onPosition = {},
            )
        }
    }
}

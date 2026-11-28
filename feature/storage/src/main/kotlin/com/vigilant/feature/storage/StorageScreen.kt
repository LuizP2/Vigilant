package com.vigilant.feature.storage

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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
import com.vigilant.core.common.SystemIntents
import com.vigilant.core.designsystem.component.Badge
import com.vigilant.core.designsystem.component.BannerCard
import com.vigilant.core.designsystem.component.ButtonTone
import com.vigilant.core.designsystem.component.ProgressBar
import com.vigilant.core.designsystem.component.SegmentedControl
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.component.VigilantIconButton
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.designsystem.theme.VigilantTextStyles
import com.vigilant.core.model.StorageEntry
import com.vigilant.core.model.StorageInsights
import com.vigilant.core.model.StorageScanState
import com.vigilant.core.model.StorageScanSummary
import com.vigilant.core.model.StorageUsage

@Composable
fun StorageRoute(onOpenFolder: (String) -> Unit, onBack: () -> Unit, viewModel: StorageViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val folder by viewModel.folder.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val hasAccess by viewModel.hasAccess.collectAsStateWithLifecycle()
    val legacyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.onResume() }

    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }

    StorageScreen(
        isRoot = viewModel.isRoot,
        nowMs = viewModel.now(),
        hasAccess = hasAccess,
        volume = if (viewModel.isRoot) viewModel.volume else null,
        scanState = scanState,
        summary = summary,
        folder = folder,
        tab = tab,
        children = viewModel.children.collectAsLazyPagingItems(),
        largest = viewModel.largest.collectAsLazyPagingItems(),
        onTab = viewModel::setTab,
        onScan = viewModel::scan,
        onOpenFolder = onOpenFolder,
        onBack = onBack,
        onGrant = {
            if (Build.VERSION.SDK_INT >= 30) context.startActivity(SystemIntents.allFilesAccess(context.packageName))
            else legacyPermission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        },
    )
}

@Composable
fun StorageScreen(
    isRoot: Boolean,
    nowMs: Long,
    hasAccess: Boolean,
    volume: StorageUsage?,
    scanState: StorageScanState,
    summary: StorageScanSummary?,
    folder: StorageEntry?,
    tab: StorageTab,
    children: LazyPagingItems<StorageEntry>,
    largest: LazyPagingItems<StorageEntry>,
    onTab: (StorageTab) -> Unit,
    onScan: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onBack: () -> Unit,
    onGrant: () -> Unit,
) {
    val c = Vigilant.colors
    val showLargest = isRoot && tab == StorageTab.LARGEST
    val items = if (showLargest) largest else children
    val parentBytes = folder?.sizeBytes ?: summary?.totalBytes ?: 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(key = "header") {
            if (isRoot) RootHeader() else FolderHeader(folder, summary?.rootPath, onBack)
        }
        if (!hasAccess) {
            item(key = "permission") {
                BannerCard(
                    title = "Permitir acesso a todos os arquivos",
                    hint = "Necessário para medir o tamanho de cada pasta",
                    actionLabel = "Permitir",
                    onAction = onGrant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        if (isRoot) {
            item(key = "overview") { OverviewCard(volume, summary, scanState, nowMs, hasAccess, onScan) }
            item(key = "tabs") {
                SegmentedControl(
                    options = listOf(StorageTab.FOLDERS to "Pastas", StorageTab.LARGEST to "Maiores arquivos"),
                    selected = tab, onSelect = onTab, itemHeight = 36.dp, fill = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
                )
            }
        }
        items(count = items.itemCount, key = items.itemKey { it.path }) { i ->
            items[i]?.let { entry ->
                StorageRow(
                    entry = entry,
                    parentBytes = if (showLargest) summary?.totalBytes ?: 0L else parentBytes,
                    nowMs = nowMs,
                    location = if (showLargest) relative(entry.parentPath, summary?.rootPath) else null,
                    onOpen = if (entry.isDirectory) ({ onOpenFolder(entry.path) }) else null,
                )
            }
        }
        if (items.itemCount == 0 && summary != null) {
            item(key = "empty") {
                Text(if (showLargest) "Nenhum arquivo encontrado." else "Pasta vazia.", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary, modifier = Modifier.padding(24.dp))
            }
        }
        if (isRoot && (summary?.skippedDirectories ?: 0) > 0) {
            item(key = "skipped") {
                Text(
                    "${Format.plural(summary!!.skippedDirectories, "pasta protegida", "pastas protegidas")} pelo Android não puderam ser lidas (ex.: Android/data), então não entram na conta.",
                    style = MaterialTheme.typography.labelSmall, color = c.textSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun RootHeader() {
    Column(Modifier.padding(start = 4.dp, top = 20.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Espaço", style = MaterialTheme.typography.headlineMedium, color = Vigilant.colors.text)
        Text("O que está ocupando o armazenamento", style = MaterialTheme.typography.bodyMedium, color = Vigilant.colors.textSecondary)
    }
}

@Composable
private fun FolderHeader(folder: StorageEntry?, rootPath: String?, onBack: () -> Unit) {
    val c = Vigilant.colors
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        VigilantIconButton(VigilantIcons.Back, "Voltar", onBack, tone = ButtonTone.Ghost, iconSize = 22.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(folder?.name ?: "…", style = MaterialTheme.typography.headlineSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(relative(folder?.path, rootPath), style = VigilantTextStyles.Mono, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        folder?.let {
            Column(horizontalAlignment = Alignment.End) {
                Text(Format.bytes(it.sizeBytes), style = VigilantTextStyles.MetricMedium, color = c.text)
                Text(Format.compactCount(it.fileCount) + " arquivos", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
        }
    }
}

@Composable
private fun OverviewCard(volume: StorageUsage?, summary: StorageScanSummary?, state: StorageScanState, nowMs: Long, hasAccess: Boolean, onScan: () -> Unit) {
    val c = Vigilant.colors
    VigilantCard(radius = 16.dp, contentPadding = PaddingValues(16.dp), spacing = 12.dp) {
        volume?.let {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Armazenamento interno", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                    Text("${Format.gigabytes(it.usedBytes)} de ${Format.gigabytes(it.totalBytes)} GB", style = VigilantTextStyles.MetricLarge, color = c.text)
                }
                Text("${Format.gigabytes(it.freeBytes)} GB livres", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
            }
            ProgressBar(it.usedFraction, if (it.usedFraction > 0.9f) c.danger else c.accent)
        }
        when (state) {
            is StorageScanState.Scanning -> {
                Text("Lendo pastas… ${Format.compactCount(state.filesSeen)} arquivos · ${Format.bytes(state.bytesSeen)}", style = MaterialTheme.typography.bodyMedium, color = c.text)
                LinearProgressIndicator(Modifier.fillMaxWidth().clip(RoundedCornerShape(2.dp)), color = c.accent, trackColor = c.outline)
            }
            else -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        state is StorageScanState.Failed -> state.message
                        summary == null -> "Ainda não escaneado"
                        else -> "Escaneado ${Format.ago(nowMs, summary.scannedAtMs)} · ${Format.compactCount(summary.fileCount)} arquivos · ${Format.bytes(summary.totalBytes)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state is StorageScanState.Failed) c.danger else c.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                VigilantButton(if (summary == null) "Escanear" else "Escanear de novo", onScan, enabled = hasAccess, height = 36.dp, tone = if (summary == null) ButtonTone.Primary else ButtonTone.Outline)
            }
        }
    }
}

@Composable
private fun StorageRow(entry: StorageEntry, parentBytes: Long, nowMs: Long, location: String?, onOpen: (() -> Unit)?) {
    val c = Vigilant.colors
    val share = StorageInsights.share(entry, parentBytes)
    val stale = StorageInsights.isLargeAndOld(entry, nowMs)
    VigilantCard(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .then(if (onOpen != null) Modifier.clickable(role = Role.Button, onClickLabel = "Abrir ${entry.name}", onClick = onOpen) else Modifier),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        spacing = 8.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                if (entry.isDirectory) VigilantIcons.Folder else VigilantIcons.File, null,
                tint = if (entry.isDirectory) c.accent else c.textSecondary, modifier = Modifier.size(22.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(entry.name, style = MaterialTheme.typography.titleSmall, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (stale) Badge("Antigo", c.warning, c.warningSurface)
                    Text(
                        location ?: buildString {
                            if (entry.isDirectory) append(Format.compactCount(entry.fileCount)).append(" arquivos · ")
                            append("modificado ").append(Format.age(nowMs, entry.lastModifiedMs))
                        },
                        style = MaterialTheme.typography.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(Format.bytes(entry.sizeBytes), style = VigilantTextStyles.MetricSmall, color = if (stale) c.warning else c.text, maxLines = 1)
                Text("${(share * 100).toInt()}%", style = VigilantTextStyles.Mono, color = c.textSecondary)
            }
            if (onOpen != null) Icon(VigilantIcons.Chevron, null, tint = c.textSecondary, modifier = Modifier.size(16.dp))
        }
        ProgressBar(share, if (stale) c.warning else c.accent)
    }
}

/** "/storage/emulated/0/DCIM/Camera" → "DCIM / Camera". */
internal fun relative(path: String?, root: String?): String {
    if (path == null) return ""
    val rel = if (root != null && path.startsWith(root)) path.removePrefix(root).trimStart('/') else path
    return rel.split('/').filter { it.isNotEmpty() }.joinToString(" / ").ifEmpty { "Armazenamento interno" }
}

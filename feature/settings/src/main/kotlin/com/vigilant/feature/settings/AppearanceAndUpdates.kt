package com.vigilant.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vigilant.core.common.Format
import com.vigilant.core.designsystem.component.ButtonTone
import com.vigilant.core.designsystem.component.ProgressBar
import com.vigilant.core.designsystem.component.RowDivider
import com.vigilant.core.designsystem.component.SettingRow
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.component.VigilantListCard
import com.vigilant.core.designsystem.component.VigilantSwitch
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.designsystem.theme.VigilantPalettes
import com.vigilant.core.model.AppTheme
import com.vigilant.core.update.UpdateState

/** Grid of palette swatches; each one previews its own colors, not the current theme's. */
@Composable
internal fun ThemePicker(selected: AppTheme, onSelect: (AppTheme) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTheme.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { theme -> ThemeSwatch(theme, theme == selected, { onSelect(theme) }, Modifier.weight(1f)) }
                if (row.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ThemeSwatch(theme: AppTheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val p = VigilantPalettes.of(theme)
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(shape)
            .background(p.background)
            .border(if (selected) 2.dp else 1.dp, if (selected) Vigilant.colors.accent else Vigilant.colors.outline, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Mini dashboard: a surface bar with an accent sparkline stub and a warning dot.
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.surface).border(1.dp, p.outline, RoundedCornerShape(8.dp)).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.width(28.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(p.accent))
            Box(Modifier.width(16.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(p.textSecondary))
            Box(Modifier.weight(1f))
            Box(Modifier.size(8.dp).clip(CircleShape).background(p.warning))
            Box(Modifier.size(8.dp).clip(CircleShape).background(p.danger))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(theme.label, style = MaterialTheme.typography.labelLarge, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (selected) Icon(VigilantIcons.Check, contentDescription = "Selecionado", tint = p.accent, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
internal fun UpdatesCard(
    currentVersion: String,
    state: UpdateState,
    autoCheck: Boolean,
    onAutoCheck: (Boolean) -> Unit,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    val c = Vigilant.colors
    VigilantListCard {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Versão $currentVersion", style = MaterialTheme.typography.bodyLarge, color = c.text)
                    Text(state.statusText(), style = MaterialTheme.typography.bodySmall, color = if (state is UpdateState.Failed) c.danger else c.textSecondary)
                }
            }
            if (state is UpdateState.Downloading) ProgressBar(state.progress, c.accent)
            if (state is UpdateState.Available && state.release.notes.isNotBlank()) {
                VigilantCard(spacing = 4.dp) {
                    Text("Novidades", style = MaterialTheme.typography.labelLarge, color = c.text)
                    Text(state.release.notes.take(600), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
            }
            when (state) {
                is UpdateState.Available -> VigilantButton("Baixar e instalar · ${Format.bytes(state.release.apkSize)}", onDownload, modifier = Modifier.fillMaxWidth())
                is UpdateState.ReadyToInstall -> VigilantButton("Instalar versão ${state.release.version}", onInstall, modifier = Modifier.fillMaxWidth())
                is UpdateState.Downloading, UpdateState.Checking -> VigilantButton("Aguarde…", {}, enabled = false, modifier = Modifier.fillMaxWidth())
                else -> VigilantButton("Procurar atualização", onCheck, tone = ButtonTone.Outline, leading = VigilantIcons.Refresh, modifier = Modifier.fillMaxWidth())
            }
        }
        RowDivider()
        SettingRow("Verificar automaticamente", "Uma vez por dia, com notificação quando houver versão nova") {
            VigilantSwitch(autoCheck, onAutoCheck, "Verificar atualizações automaticamente")
        }
    }
}

private fun UpdateState.statusText(): String = when (this) {
    UpdateState.Idle -> "Toque para procurar uma versão nova"
    UpdateState.Checking -> "Procurando…"
    is UpdateState.UpToDate -> "Você está na versão mais recente"
    is UpdateState.Available -> "Versão ${release.version} disponível"
    is UpdateState.Downloading -> "Baixando ${release.version}… ${(progress * 100).toInt()}%"
    is UpdateState.ReadyToInstall -> "Download verificado. Pronto para instalar"
    is UpdateState.Failed -> message
}

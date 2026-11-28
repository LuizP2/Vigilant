package com.vigilant.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import com.vigilant.core.designsystem.component.ButtonTone
import com.vigilant.core.designsystem.component.VigilantIconButton
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vigilant.core.designsystem.component.RowDivider
import com.vigilant.core.designsystem.component.SegmentedControl
import com.vigilant.core.designsystem.component.SettingRow
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantListCard
import com.vigilant.core.designsystem.component.VigilantSwitch
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.model.PrivilegeStatus
import com.vigilant.core.model.SystemTweaksState

/** Shizuku row of the permissions card: one clear next step for each state. */
@Composable
internal fun ShizukuRow(status: PrivilegeStatus, onInstall: () -> Unit, onOpen: () -> Unit, onAuthorize: () -> Unit, onInfo: () -> Unit) {
    val c = Vigilant.colors
    val granted = status == PrivilegeStatus.GRANTED
    SettingRow(
        title = "Shizuku (ADB)",
        hint = when (status) {
            PrivilegeStatus.UNAVAILABLE -> "Não instalado. Libera parada forçada, restrição real de segundo plano e CPU/RAM por app"
            PrivilegeStatus.NOT_RUNNING -> "Instalado, mas parado. Abra o Shizuku e inicie pela depuração sem fio"
            PrivilegeStatus.NOT_GRANTED -> "Em execução. Autorize o Vigilant a usá-lo"
            PrivilegeStatus.GRANTED -> "Conectado: otimizações avançadas liberadas"
        },
        leading = {
            Icon(
                if (granted) VigilantIcons.Check else VigilantIcons.Alert,
                contentDescription = if (granted) "Concedida" else "Pendente",
                tint = if (granted) c.accent else c.warning,
                modifier = Modifier.size(20.dp),
            )
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VigilantIconButton(VigilantIcons.Info, "O que é o Shizuku?", onInfo, tone = ButtonTone.Ghost, iconSize = 20.dp)
            when (status) {
                PrivilegeStatus.UNAVAILABLE -> VigilantButton("Instalar", onInstall, height = 36.dp)
                PrivilegeStatus.NOT_RUNNING -> VigilantButton("Abrir", onOpen, height = 36.dp)
                PrivilegeStatus.NOT_GRANTED -> VigilantButton("Autorizar", onAuthorize, height = 36.dp)
                PrivilegeStatus.GRANTED -> Unit
            }
        }
    }
}

/** System-level tweaks that need the privileged shell. Disabled (with a reason) without it. */
@Composable
internal fun AdvancedCard(
    granted: Boolean,
    deepDozeOnLock: Boolean,
    tweaks: SystemTweaksState?,
    onDeepDoze: (Boolean) -> Unit,
    onFreezer: (Boolean) -> Unit,
    onAnimationScale: (Float) -> Unit,
) {
    val c = Vigilant.colors
    VigilantListCard {
        if (!granted) {
            Text(
                "Conecte o Shizuku em Permissões para liberar estas opções.",
                style = MaterialTheme.typography.bodySmall, color = c.warning,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
            RowDivider()
        }
        SettingRow("Economia profunda ao bloquear", "Entra em Doze assim que a tela apaga, em vez de esperar até 1 h") {
            VigilantSwitch(deepDozeOnLock && granted, { if (granted) onDeepDoze(it) }, "Economia profunda ao bloquear")
        }
        RowDivider()
        SettingRow("Congelar apps em cache", "O Android congela apps em segundo plano: zero CPU até você voltar a eles. Vale após reiniciar") {
            VigilantSwitch(tweaks?.cachedAppsFreezer == true, { if (granted) onFreezer(it) }, "Congelar apps em cache")
        }
        RowDivider()
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Velocidade das animações", style = MaterialTheme.typography.bodyLarge, color = c.text)
            Text("Animações mais curtas deixam o celular mais ágil", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            SegmentedControl(
                options = listOf(1f to "Normal", 0.5f to "Rápidas", 0f to "Desligadas"),
                selected = tweaks?.animationScale ?: -1f,
                onSelect = { if (granted) onAnimationScale(it) },
                itemHeight = 36.dp, fill = true, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

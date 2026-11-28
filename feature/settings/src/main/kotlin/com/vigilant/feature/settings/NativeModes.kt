package com.vigilant.feature.settings

import androidx.compose.runtime.Composable
import com.vigilant.core.designsystem.component.SettingRow
import com.vigilant.core.designsystem.component.VigilantListCard
import com.vigilant.core.designsystem.component.VigilantSwitch

/** The phone's own battery saver: Vigilant shows it, can flip it (Shizuku) and steps back while it is on. */
@Composable
fun NativeModesCard(batterySaver: Boolean, granted: Boolean, onBatterySaver: (Boolean) -> Unit) {
    val subtitle = when {
        batterySaver -> "Ligada: limpezas automáticas pausadas, o Android cuida do segundo plano"
        granted -> "Desligada"
        else -> "Desligada. Sem o Shizuku, o botão abre a página do Android"
    }
    VigilantListCard {
        SettingRow(TITLE, subtitle) { VigilantSwitch(batterySaver, onBatterySaver, TITLE) }
    }
}

private const val TITLE = "Economia de energia do Android"

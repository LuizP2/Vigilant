package com.vigilant.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vigilant.core.designsystem.component.ButtonTone
import com.vigilant.core.designsystem.component.RadioCard
import com.vigilant.core.designsystem.component.RadioDot
import com.vigilant.core.designsystem.component.RowDivider
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.component.VigilantTextField
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.domain.DnsState
import com.vigilant.core.model.AdBlockDns
import com.vigilant.core.model.PrivateDns
import com.vigilant.core.model.PrivateDnsMode

private const val CUSTOM = "custom"

/**
 * Ad-blocking DNS via Android's Private DNS. With Shizuku: pick, apply, and revert to exactly what
 * was there before. Without it: copy the address and open the system page.
 */
@Composable
fun AdBlockDnsCard(
    state: DnsState?,
    message: String?,
    onApply: (String) -> Unit,
    onRevert: () -> Unit,
    onCopy: (String) -> Unit,
    onOpenNetworkSettings: () -> Unit,
) {
    val c = Vigilant.colors
    val granted = state?.granted == true
    var choice by rememberSaveable { mutableStateOf(AdBlockDns.providers.first().hostname) }
    var custom by rememberSaveable { mutableStateOf("") }
    val host = if (choice == CUSTOM) custom.trim().lowercase() else choice
    val valid = AdBlockDns.isValidHostname(host)

    VigilantCard {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("DNS sem anúncios", style = MaterialTheme.typography.bodyLarge, color = c.text)
            Text(
                "Usa o DNS privado do próprio Android para bloquear os endereços de anúncios, inclusive dentro dos jogos. Vale no Wi-Fi e nos dados móveis.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
        }
        state?.current?.let { Text("Agora: " + describe(it), style = MaterialTheme.typography.labelMedium, color = c.text) }

        AdBlockDns.providers.forEach { p ->
            RadioCard(selected = choice == p.hostname, onClick = { choice = p.hostname }, modifier = Modifier.fillMaxWidth()) {
                RadioDot(choice == p.hostname)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(p.name, style = MaterialTheme.typography.bodyLarge, color = c.text)
                    Text(p.description, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                }
            }
        }
        RadioCard(selected = choice == CUSTOM, onClick = { choice = CUSTOM }, modifier = Modifier.fillMaxWidth()) {
            RadioDot(choice == CUSTOM)
            Text("Outro endereço", style = MaterialTheme.typography.bodyLarge, color = c.text, modifier = Modifier.weight(1f))
        }
        if (choice == CUSTOM) {
            VigilantTextField(
                value = custom,
                onValueChange = { custom = it },
                label = "Nome do host (ex.: dns.nextdns.io)",
                isError = custom.isNotBlank() && !valid,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (granted) {
            VigilantButton("Aplicar", { onApply(host) }, enabled = valid && state?.current != PrivateDns.hostname(host), modifier = Modifier.fillMaxWidth())
        } else {
            Text(
                "Sem o Shizuku: copie o endereço e cole em Configurações › Rede e internet › DNS privado › Nome do host do provedor.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VigilantButton("Copiar endereço", { onCopy(host) }, tone = ButtonTone.Outline, enabled = valid, modifier = Modifier.weight(1f))
                VigilantButton("Abrir rede", onOpenNetworkSettings, tone = ButtonTone.Outline, modifier = Modifier.weight(1f))
            }
        }

        state?.backup?.let { before ->
            RowDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Antes: " + describe(before), style = MaterialTheme.typography.labelMedium, color = c.text)
                    Text(
                        if (granted) "Volta exatamente para o que estava antes do Vigilant mudar"
                        else "Conecte o Shizuku para reverter, ou mude em DNS privado",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }
                VigilantButton("Reverter", onRevert, tone = ButtonTone.Outline, enabled = granted, height = 40.dp)
            }
        }

        Text(
            "Alguns jogos param de dar a recompensa de \"assistir anúncio\" com o DNS ligado. Se precisar, é só reverter.",
            style = MaterialTheme.typography.labelSmall,
            color = c.textSecondary,
        )
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.accent) }
    }
}

private fun describe(dns: PrivateDns) = when (dns.mode) {
    PrivateDnsMode.OFF -> "Desligado"
    PrivateDnsMode.AUTOMATIC -> "Automático"
    PrivateDnsMode.HOSTNAME -> AdBlockDns.providers.firstOrNull { it.hostname == dns.hostname }?.let { "${dns.hostname} (${it.name})" } ?: dns.hostname.orEmpty()
}

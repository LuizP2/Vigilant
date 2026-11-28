package com.vigilant.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vigilant.core.designsystem.component.ButtonTone
import com.vigilant.core.designsystem.component.VigilantBottomSheet
import com.vigilant.core.designsystem.component.VigilantButton
import com.vigilant.core.designsystem.component.VigilantCard
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.core.model.PrivilegeStatus

/** Bottom sheet wrapper for [ShizukuGuide]. */
@Composable
internal fun ShizukuGuideSheet(
    status: PrivilegeStatus,
    onInstall: () -> Unit,
    onDeveloperOptions: () -> Unit,
    onDismiss: () -> Unit,
) {
    VigilantBottomSheet(onDismiss = onDismiss) {
        Column(Modifier.heightIn(max = 640.dp).verticalScroll(rememberScrollState())) {
            ShizukuGuide(status, onInstall, onDeveloperOptions, onDismiss)
        }
    }
}

/**
 * Plain-language explanation for people who never heard of Shizuku: what it is, what it unlocks,
 * how to turn it on step by step (wireless debugging, no computer), and whether it is safe.
 */
@Composable
fun ShizukuGuide(
    status: PrivilegeStatus,
    onInstall: () -> Unit,
    onDeveloperOptions: () -> Unit,
    onDone: () -> Unit,
) {
    val c = Vigilant.colors
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("O que é o Shizuku?", style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
            Body(
                "O Shizuku é um app gratuito e de código aberto que empresta ao Vigilant as permissões avançadas que o próprio Android " +
                    "reserva para desenvolvedores, as mesmas de quem conecta o celular num computador. Funciona sem root e sem computador.",
            )
            StatusLine(status)
        }

        Section("O que ele libera no Vigilant") {
            Bullet("CPU e memória de cada app na lista de Processos")
            Bullet("Parar um app de verdade, até se ele estiver aberto, e parar serviços específicos")
            Bullet("Impedir que um app rode escondido em segundo plano, bloqueado pelo próprio Android")
            Bullet("Economia profunda de bateria assim que a tela apaga")
            Bullet("Congelar apps em cache e acelerar as animações")
        }

        Section("Como ativar (uma vez, uns 5 minutos)") {
            Step(1, "Instale o Shizuku", "Ele é gratuito, na Play Store ou no site oficial.")
            Step(2, "Libere as Opções do desenvolvedor", "Configurações › Sobre o telefone › toque 7 vezes em \"Número da versão\" (ou \"Versão do MIUI/One UI\"). Aparece \"Você agora é um desenvolvedor\".")
            Step(3, "Ligue a Depuração sem fio", "Conectado a um Wi-Fi, vá em Opções do desenvolvedor › Depuração sem fio e ative.")
            Step(4, "Pareie o Shizuku", "Abra o Shizuku › \"Parear\". Depois, em Depuração sem fio, toque em \"Parear dispositivo com código de pareamento\" e digite o código na notificação do Shizuku.")
            Step(5, "Inicie e autorize", "No Shizuku, toque em \"Iniciar\". Volte aqui e toque em \"Autorizar\" ao lado do Shizuku.")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                VigilantButton("Baixar Shizuku", onInstall, height = 44.dp, modifier = Modifier.fillMaxWidth())
                VigilantButton("Abrir Opções do desenvolvedor", onDeveloperOptions, tone = ButtonTone.Outline, height = 44.dp, modifier = Modifier.fillMaxWidth())
            }
        }

        Section("Bom saber") {
            Bullet("Ao reiniciar o celular o Shizuku para. Abra-o e toque em \"Iniciar\" de novo; o pareamento fica salvo.")
            Bullet("A Depuração sem fio exige Android 11 ou mais novo. No Android 8 a 10, o Shizuku é iniciado uma vez por um computador (o app explica como).")
            Bullet("Sem o Shizuku o Vigilant continua funcionando, só sem esses extras.")
        }

        VigilantCard {
            Text("É seguro?", style = MaterialTheme.typography.bodyLarge, color = c.text, modifier = Modifier.semantics { heading() })
            Body(
                "Sim. O Shizuku só dá acesso aos apps que você autorizar, e você pode tirar a permissão a qualquer momento no próprio Shizuku. " +
                    "O Vigilant usa só comandos fixos (parar apps, restringir segundo plano, ler CPU e memória, ajustes de animação) e " +
                    "recusa qualquer outro. Nada sai do seu celular.",
            )
        }

        VigilantButton("Entendi", onDone, tone = ButtonTone.Outline, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun StatusLine(status: PrivilegeStatus) {
    val c = Vigilant.colors
    val (text, color) = when (status) {
        PrivilegeStatus.UNAVAILABLE -> "No seu celular: ainda não instalado" to c.warning
        PrivilegeStatus.NOT_RUNNING -> "No seu celular: instalado, mas parado (siga do passo 3)" to c.warning
        PrivilegeStatus.NOT_GRANTED -> "No seu celular: rodando, falta só autorizar (passo 5)" to c.warning
        PrivilegeStatus.GRANTED -> "No seu celular: conectado e funcionando" to c.success
    }
    Text(text, style = MaterialTheme.typography.labelLarge, color = color)
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = Vigilant.colors.text, modifier = Modifier.semantics { heading() })
        content()
    }
}

@Composable
private fun Body(text: String) =
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Vigilant.colors.textSecondary)

@Composable
private fun Bullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.padding(top = 7.dp).size(5.dp).clip(CircleShape).background(Vigilant.colors.accent))
        Body(text)
    }
}

@Composable
private fun Step(number: Int, title: String, detail: String) {
    val c = Vigilant.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(c.surfaceSelected), contentAlignment = Alignment.Center) {
            Text("$number", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = c.accent)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = c.text)
            Body(detail)
        }
    }
}

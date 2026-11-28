package com.vigilant.feature.presets

import androidx.compose.ui.graphics.vector.ImageVector
import com.vigilant.core.common.Format
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.model.BackgroundLimit
import com.vigilant.core.model.LaunchTarget
import com.vigilant.core.model.Preset
import com.vigilant.core.model.PresetIcon
import com.vigilant.core.model.PresetResult
import com.vigilant.core.model.UsageProfile

fun PresetIcon.vector(): ImageVector = when (this) {
    PresetIcon.GAME -> VigilantIcons.Game
    PresetIcon.CAMERA -> VigilantIcons.Camera
    PresetIcon.FOCUS -> VigilantIcons.Focus
    PresetIcon.BATTERY -> VigilantIcons.Battery
    PresetIcon.MUSIC -> VigilantIcons.Music
    PresetIcon.CLEAN -> VigilantIcons.Sparkle
}

fun idleLabel(minutes: Int) = when (minutes) {
    0 -> "Todos"
    60 -> "1 h"
    else -> "$minutes min"
}

fun UsageProfile.label() = when (this) {
    UsageProfile.ECONOMY -> "Economia"
    UsageProfile.BALANCED -> "Equilíbrio"
    UsageProfile.PERFORMANCE -> "Desempenho"
}

fun UsageProfile.shortLabel() = when (this) {
    UsageProfile.ECONOMY -> "Econ."
    UsageProfile.BALANCED -> "Equil."
    UsageProfile.PERFORMANCE -> "Máx."
}

fun BackgroundLimit.label() = when (this) {
    BackgroundLimit.DEFAULT -> "Padrão"
    BackgroundLimit.FOUR -> "4"
    BackgroundLimit.TWO -> "2"
    BackgroundLimit.NONE -> "Nenhum"
}

/** Short human list of what a preset does, used on its card. */
fun Preset.summary(): List<String> = buildList {
    if (triggerCount > 0) add(
        if (triggerApps.isNotEmpty()) "liga com " + triggerApps.joinToString(", ") { it.label }
        else "liga com " + Format.plural(triggerCount, "app", "apps"),
    )
    if (cleanBackground) add(if (idleMinutes == 0) "Limpa segundo plano" else "Limpa parados há ${idleLabel(idleMinutes)}")
    if (keepCount > 0) add("mantém ${Format.plural(keepCount, "app", "apps")}")
    doNotDisturb?.let { add(if (it) "Não perturbe" else "Sem Não perturbe") }
    floatingMonitor?.let { add(if (it) "Monitor flutuante" else "Sem monitor") }
    backgroundLimit?.let { if (it != BackgroundLimit.DEFAULT) add("até ${it.label()} em cache") }
    profile?.let { add("Perfil ${it.label()}") }
    if (pauseSync) add("pausa sincronização")
    if (batterySaver) add("liga a economia de energia")
    animationScale?.let { add(if (it == 0f) "sem animações" else if (it < 1f) "animações rápidas" else "animações normais") }
    when (val l = launch) {
        LaunchTarget.Camera -> add("abre a Câmera")
        is LaunchTarget.App -> add("abre ${l.label}")
        null -> Unit
    }
}

fun PresetResult.message(): String = buildString {
    append("Modo $presetName ativo")
    clean?.let {
        append(" · ").append(Format.plural(it.killed, "app encerrado", "apps encerrados"))
        if (it.freedBytes > 0) append(" · ").append(Format.bytes(it.freedBytes)).append(" liberados")
    }
    warnings.firstOrNull()?.let { append(" · ").append(it) }
}

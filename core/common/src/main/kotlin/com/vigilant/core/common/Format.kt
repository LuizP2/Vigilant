package com.vigilant.core.common

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/** pt-BR formatters shared by every screen and by notifications. */
object Format {
    private val ptBr = Locale.forLanguageTag("pt-BR")
    private val oneDecimal = DecimalFormat("0.0", DecimalFormatSymbols(ptBr))

    private const val KB = 1024.0
    private const val MB = KB * 1024
    private const val GB = MB * 1024

    fun bytes(bytes: Long): String = when {
        bytes >= GB -> oneDecimal.format(bytes / GB) + " GB"
        bytes >= MB -> "${(bytes / MB).toLong()} MB"
        bytes >= KB -> "${(bytes / KB).toLong()} KB"
        else -> "$bytes B"
    }

    fun gigabytes(bytes: Long): String = oneDecimal.format(bytes / GB)

    fun percent(value: Float?): String = value?.let { oneDecimal.format(it) + "%" } ?: "—"

    fun percentInt(fraction: Float): String = "${(fraction * 100).toInt()}%"

    fun celsius(value: Float?): String = value?.let { "${it.toInt()} °C" } ?: "—"

    fun signedPerHour(value: Float?): String = value?.let {
        val sign = if (it >= 0) "−" else "+"
        sign + "${abs(it).toInt()}%/h"
    } ?: "—"

    /** "2 h 14 min", "5 min", "agora". */
    fun duration(ms: Long): String {
        val totalMin = ms / 60_000
        val h = totalMin / 60
        val m = totalMin % 60
        return when {
            totalMin <= 0 -> "menos de 1 min"
            h == 0L -> "$m min"
            m == 0L -> "$h h"
            else -> "$h h $m min"
        }
    }

    /** Narrow form for list columns: "2h14", "52 min", "<1 min". */
    fun compactDuration(ms: Long): String {
        val totalMin = ms / 60_000
        val h = totalMin / 60
        val m = totalMin % 60
        return when {
            totalMin <= 0 -> "<1 min"
            h == 0L -> "$m min"
            else -> "${h}h" + m.toString().padStart(2, '0')
        }
    }

    /** "hoje", "há 5 dias", "há 3 meses", "há 2 anos". */
    fun age(nowMs: Long, thenMs: Long): String {
        val days = (nowMs - thenMs) / 86_400_000L
        return when {
            days < 1 -> "hoje"
            days < 30 -> "há " + plural(days.toInt(), "dia", "dias")
            days < 365 -> "há " + plural((days / 30).toInt(), "mês", "meses")
            else -> "há " + plural((days / 365).toInt(), "ano", "anos")
        }
    }

    private val oneDecimalUp = DecimalFormat("0.0", DecimalFormatSymbols(ptBr)).apply { roundingMode = java.math.RoundingMode.HALF_UP }

    /** "980", "142 mil", "1,3 mi". */
    fun compactCount(count: Int): String = when {
        count < 1_000 -> count.toString()
        count < 1_000_000 -> "${count / 1_000} mil"
        else -> oneDecimalUp.format(count / 1_000_000.0) + " mi"
    }

    fun ago(nowMs: Long, thenMs: Long): String =
        if (thenMs <= 0) "nunca" else if (nowMs - thenMs < 60_000) "agora" else "há " + duration(nowMs - thenMs)

    fun plural(count: Int, singular: String, plural: String) = "$count " + if (count == 1) singular else plural
}

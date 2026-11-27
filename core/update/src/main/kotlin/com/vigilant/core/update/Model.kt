package com.vigilant.core.update

/** Where releases are published, e.g. "LuizP2/vigilant". Bound by the app module. */
data class UpdateConfig(val repository: String)

data class Release(
    val version: String,
    val notes: String,
    val apkUrl: String,
    val apkSize: Long,
    /** "sha256:<hex>" when GitHub reports it. */
    val digest: String?,
    val pageUrl: String,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val current: String) : UpdateState
    data class Available(val current: String, val release: Release) : UpdateState
    data class Downloading(val release: Release, val progress: Float) : UpdateState
    data class ReadyToInstall(val release: Release) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/** Semantic version comparison ("v1.10.0" > "1.9.3"); pre-release suffixes are ignored. */
object Versions {
    fun parse(raw: String): List<Int> = raw.trim().removePrefix("v").removePrefix("V")
        .substringBefore('-').substringBefore('+')
        .split('.').map { it.toIntOrNull() ?: 0 }

    fun isNewer(candidate: String, current: String): Boolean {
        val a = parse(candidate)
        val b = parse(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}

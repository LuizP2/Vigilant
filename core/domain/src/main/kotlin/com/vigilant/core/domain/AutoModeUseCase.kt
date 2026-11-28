package com.vigilant.core.domain

import javax.inject.Inject
import javax.inject.Singleton

sealed interface AutoModeEvent {
    data class Activated(val app: String, val preset: String) : AutoModeEvent
    data class Deactivated(val preset: String) : AutoModeEvent
}

@Singleton
class AutoModeUseCase @Inject constructor() {
    suspend fun tick(): AutoModeEvent? = TODO()
    companion object { const val GRACE_MS = 10_000L }
}

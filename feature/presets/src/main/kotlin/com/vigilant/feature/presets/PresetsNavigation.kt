package com.vigilant.feature.presets

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable data object PresetsDestination

/** [presetId] 0 = new preset. */
@Serializable data class PresetEditorDestination(val presetId: Long = 0)

fun NavController.navigateToPresetEditor(presetId: Long?) = navigate(PresetEditorDestination(presetId ?: 0))

fun NavGraphBuilder.presetsScreen(onEdit: (Long?) -> Unit) {
    composable<PresetsDestination> { PresetsRoute(onEdit = onEdit) }
}

fun NavGraphBuilder.presetEditorScreen(onDone: () -> Unit) {
    composable<PresetEditorDestination> { PresetEditorRoute(onDone = onDone) }
}

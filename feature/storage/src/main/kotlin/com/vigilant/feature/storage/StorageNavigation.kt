package com.vigilant.feature.storage

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** [path] null = the storage root; each folder opened pushes a new entry (back goes up one level). */
@Serializable data class StorageDestination(val path: String? = null)

fun NavController.navigateToStorageFolder(path: String) = navigate(StorageDestination(path))

fun NavGraphBuilder.storageScreen(onOpenFolder: (String) -> Unit, onBack: () -> Unit) {
    composable<StorageDestination> { StorageRoute(onOpenFolder = onOpenFolder, onBack = onBack) }
}

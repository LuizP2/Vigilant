package com.vigilant.feature.processes

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable data object ProcessesDestination

fun NavGraphBuilder.processesScreen(onOpenDetails: (String) -> Unit) {
    composable<ProcessesDestination> { ProcessesRoute(onOpenDetails = onOpenDetails) }
}

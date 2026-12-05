package com.vigilant.feature.processes

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable data object ProcessesDestination
@Serializable data object ConsumptionDestination

fun NavController.navigateToConsumption() = navigate(ConsumptionDestination)

fun NavGraphBuilder.processesScreen(onOpenDetails: (String) -> Unit, onOpenConsumption: () -> Unit = {}, onBack: () -> Unit = {}) {
    composable<ProcessesDestination> { ProcessesRoute(onOpenDetails = onOpenDetails, onOpenConsumption = onOpenConsumption) }
    composable<ConsumptionDestination> { ConsumptionRoute(onBack = onBack, onOpenDetails = onOpenDetails) }
}

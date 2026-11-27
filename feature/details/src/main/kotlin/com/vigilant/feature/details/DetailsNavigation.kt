package com.vigilant.feature.details

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable data class DetailsDestination(val packageName: String)

fun NavController.navigateToDetails(packageName: String) = navigate(DetailsDestination(packageName))

fun NavGraphBuilder.detailsScreen(onBack: () -> Unit) {
    composable<DetailsDestination> { DetailsRoute(onBack = onBack) }
}

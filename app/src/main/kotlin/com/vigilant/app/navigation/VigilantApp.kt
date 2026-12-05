package com.vigilant.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vigilant.core.designsystem.component.RowDivider
import com.vigilant.core.designsystem.icon.VigilantIcons
import com.vigilant.core.designsystem.theme.Vigilant
import com.vigilant.feature.details.detailsScreen
import com.vigilant.feature.details.navigateToDetails
import com.vigilant.feature.processes.ProcessesDestination
import com.vigilant.feature.processes.processesScreen
import com.vigilant.feature.processes.navigateToConsumption
import com.vigilant.feature.presets.PresetsDestination
import com.vigilant.feature.presets.navigateToPresetEditor
import com.vigilant.feature.presets.presetEditorScreen
import com.vigilant.feature.presets.presetsScreen
import com.vigilant.feature.settings.SettingsDestination
import com.vigilant.feature.storage.StorageDestination
import com.vigilant.feature.storage.navigateToStorageFolder
import com.vigilant.feature.storage.storageScreen
import com.vigilant.feature.settings.settingsScreen
import com.vigilant.feature.startup.StartupDestination
import com.vigilant.feature.startup.startupScreen
import kotlin.reflect.KClass

enum class TopLevelDestination(val route: Any, val routeClass: KClass<*>, val label: String, val icon: ImageVector) {
    PROCESSES(ProcessesDestination, ProcessesDestination::class, "Processos", VigilantIcons.Pulse),
    PRESETS(PresetsDestination, PresetsDestination::class, "Modos", VigilantIcons.Modes),
    STORAGE(StorageDestination(), StorageDestination::class, "Espaço", VigilantIcons.Folder),
    STARTUP(StartupDestination, StartupDestination::class, "Inicialização", VigilantIcons.Startup),
    SETTINGS(SettingsDestination, SettingsDestination::class, "Ajustes", VigilantIcons.Sliders),
}

@Composable
fun VigilantApp(navController: NavHostController = rememberNavController()) {
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val current = TopLevelDestination.entries.firstOrNull { destination.isOn(it) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Vigilant.colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
    ) {
        Box(Modifier.weight(1f)) {
            NavHost(navController, startDestination = ProcessesDestination) {
                processesScreen(
                    onOpenDetails = navController::navigateToDetails,
                    onOpenConsumption = navController::navigateToConsumption,
                    onBack = navController::popBackStack,
                )
                detailsScreen(onBack = navController::popBackStack)
                presetsScreen(onEdit = navController::navigateToPresetEditor)
                presetEditorScreen(onDone = navController::popBackStack)
                storageScreen(onOpenFolder = navController::navigateToStorageFolder, onBack = navController::popBackStack)
                startupScreen()
                settingsScreen()
            }
        }
        if (current != null) {
            BottomBar(current) { target ->
                navController.navigate(target.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }
}

private fun NavDestination?.isOn(top: TopLevelDestination) =
    this?.hierarchy?.any { it.hasRoute(top.routeClass) } == true

@Composable
internal fun BottomBar(current: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) {
    val c = Vigilant.colors
    Column(Modifier.background(c.surface)) {
        RowDivider()
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp).navigationBarsPadding(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TopLevelDestination.entries.forEach { dest ->
                val selected = dest == current
                val color = if (selected) c.accent else c.textSecondary
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .selectable(selected = selected, role = Role.Tab) { onSelect(dest) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(dest.icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                    Text(
                        dest.label,
                        color = color,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                    )
                }
            }
        }
    }
}

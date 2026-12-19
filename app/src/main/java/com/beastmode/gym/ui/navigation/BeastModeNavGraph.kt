package com.beastmode.gym.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.beastmode.gym.domain.repository.BeastModeRepository
import com.beastmode.gym.ui.screens.evolution.EvolutionScreen
import com.beastmode.gym.ui.screens.evolution.EvolutionViewModel
import com.beastmode.gym.ui.screens.finish.FinishScreen
import com.beastmode.gym.ui.screens.finish.FinishViewModel
import com.beastmode.gym.ui.screens.home.HomeScreen
import com.beastmode.gym.ui.screens.home.HomeViewModel
import com.beastmode.gym.ui.screens.routines.RoutineEditorScreen
import com.beastmode.gym.ui.screens.routines.RoutinesScreen
import com.beastmode.gym.ui.screens.routines.RoutinesViewModel
import com.beastmode.gym.ui.screens.settings.SettingsScreen
import com.beastmode.gym.ui.screens.settings.SettingsViewModel
import com.beastmode.gym.ui.screens.workout.ExerciseLogScreen
import com.beastmode.gym.ui.screens.workout.SessionHomeScreen
import com.beastmode.gym.ui.screens.workout.WorkoutViewModel
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.TextSecondary

object BeastModeRoutes {
    const val HOME = "home"
    const val ROUTINES = "routines"
    const val EVOLUTION = "evolution"
    const val SETTINGS = "settings"

    const val ROUTINE_EDITOR = "routine_editor/{routineId}"
    const val WORKOUT_GRAPH = "workout_graph/{routineId}"
    const val SESSION_HOME = "session_home"
    const val EXERCISE_LOG = "exercise_log/{planKey}"
    const val FINISH = "finish/{sessionId}"

    fun routineEditor(routineId: String) = "routine_editor/$routineId"
    fun workoutGraph(routineId: String) = "workout_graph/$routineId"
    fun exerciseLog(planKey: String) = "exercise_log/$planKey"
    fun finish(sessionId: Long) = "finish/$sessionId"
}

private data class MainTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun BeastModeNavGraph(repository: BeastModeRepository) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val mainTabs = remember {
        listOf(
            MainTabItem(BeastModeRoutes.HOME, "Arena", Icons.Default.Bolt),
            MainTabItem(BeastModeRoutes.ROUTINES, "Rutinas", Icons.AutoMirrored.Filled.ListAlt),
            MainTabItem(BeastModeRoutes.EVOLUTION, "Evolución", Icons.AutoMirrored.Filled.ShowChart),
            MainTabItem(BeastModeRoutes.SETTINGS, "Ajustes", Icons.Default.Settings)
        )
    }

    val showBottomBar = mainTabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = ObsidianBlack,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = SurfaceCard,
                    tonalElevation = 0.dp
                ) {
                    mainTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ObsidianBlack,
                                selectedTextColor = BeastOrange,
                                indicatorColor = BeastOrange,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BeastModeRoutes.HOME,
            modifier = Modifier.padding(
                top = if (showBottomBar) innerPadding.calculateTopPadding() else 0.dp,
                bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp
            )
        ) {
            // Tab 1: Entrenar
            composable(BeastModeRoutes.HOME) {
                val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory(repository))
                HomeScreen(
                    viewModel = vm,
                    onStartWorkout = { routineId ->
                        navController.navigate(BeastModeRoutes.workoutGraph(routineId))
                    }
                )
            }

            // Tab 2: Rutinas
            composable(BeastModeRoutes.ROUTINES) {
                val vm: RoutinesViewModel = viewModel(factory = RoutinesViewModel.factory(repository))
                RoutinesScreen(
                    viewModel = vm,
                    onEditRoutine = { routineId ->
                        navController.navigate(BeastModeRoutes.routineEditor(routineId))
                    },
                    onCreateRoutine = {
                        navController.navigate(BeastModeRoutes.routineEditor("new"))
                    }
                )
            }

            composable(
                route = BeastModeRoutes.ROUTINE_EDITOR,
                arguments = listOf(navArgument("routineId") { type = NavType.StringType })
            ) { entry ->
                val routineId = entry.arguments?.getString("routineId").orEmpty()
                val vm: RoutinesViewModel = viewModel(factory = RoutinesViewModel.factory(repository))
                RoutineEditorScreen(
                    routineId = routineId,
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Tab 3: Evolución
            composable(BeastModeRoutes.EVOLUTION) {
                val vm: EvolutionViewModel = viewModel(factory = EvolutionViewModel.factory(repository))
                EvolutionScreen(viewModel = vm)
            }

            // Tab 4: Ajustes
            composable(BeastModeRoutes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(repository))
                SettingsScreen(viewModel = vm)
            }

            // Active Workout Nested Graph (Session Home + Exercise Log Screen sharing WorkoutViewModel)
            navigation(
                route = BeastModeRoutes.WORKOUT_GRAPH,
                startDestination = BeastModeRoutes.SESSION_HOME,
                arguments = listOf(navArgument("routineId") { type = NavType.StringType })
            ) {
                composable(BeastModeRoutes.SESSION_HOME) { entry ->
                    val parentEntry = remember(entry) {
                        navController.getBackStackEntry(BeastModeRoutes.WORKOUT_GRAPH)
                    }
                    val routineId = parentEntry.arguments?.getString("routineId").orEmpty()
                    val vm: WorkoutViewModel = viewModel(
                        viewModelStoreOwner = parentEntry,
                        factory = WorkoutViewModel.factory(routineId, repository)
                    )
                    SessionHomeScreen(
                        viewModel = vm,
                        onOpenExercise = { planKey ->
                            navController.navigate(BeastModeRoutes.exerciseLog(planKey))
                        },
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToFinish = { sessionId ->
                            navController.navigate(BeastModeRoutes.finish(sessionId)) {
                                popUpTo(BeastModeRoutes.HOME) { inclusive = false }
                            }
                        }
                    )
                }

                composable(
                    route = BeastModeRoutes.EXERCISE_LOG,
                    arguments = listOf(navArgument("planKey") { type = NavType.StringType })
                ) { entry ->
                    val parentEntry = remember(entry) {
                        navController.getBackStackEntry(BeastModeRoutes.WORKOUT_GRAPH)
                    }
                    val routineId = parentEntry.arguments?.getString("routineId").orEmpty()
                    val planKey = entry.arguments?.getString("planKey").orEmpty()
                    val vm: WorkoutViewModel = viewModel(
                        viewModelStoreOwner = parentEntry,
                        factory = WorkoutViewModel.factory(routineId, repository)
                    )
                    ExerciseLogScreen(
                        planKey = planKey,
                        viewModel = vm,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToFinish = { sessionId ->
                            navController.navigate(BeastModeRoutes.finish(sessionId)) {
                                popUpTo(BeastModeRoutes.HOME) { inclusive = false }
                            }
                        }
                    )
                }
            }

            // Finish Screen
            composable(
                route = BeastModeRoutes.FINISH,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { entry ->
                val sessionId = entry.arguments?.getLong("sessionId") ?: 0L
                val vm: FinishViewModel = viewModel(
                    factory = FinishViewModel.factory(sessionId, repository)
                )
                FinishScreen(
                    viewModel = vm,
                    onDoneClick = {
                        navController.navigate(BeastModeRoutes.HOME) {
                            popUpTo(BeastModeRoutes.HOME) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}

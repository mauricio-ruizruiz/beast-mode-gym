package com.beastmode.gym.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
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
import com.beastmode.gym.ui.theme.SubtleBorder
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
            MainTabItem(BeastModeRoutes.ROUTINES, "Rutinas", Icons.Default.FitnessCenter),
            MainTabItem(BeastModeRoutes.EVOLUTION, "Evolución", Icons.AutoMirrored.Filled.TrendingUp),
            MainTabItem(BeastModeRoutes.SETTINGS, "Ajustes", Icons.Default.Settings)
        )
    }

    val showBottomBar = mainTabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = ObsidianBlack,
        bottomBar = {
            if (showBottomBar) {
                BeastBottomNavigationBar(
                    tabs = mainTabs,
                    currentRoute = currentRoute,
                    onSelectTab = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BeastModeRoutes.HOME,
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(180)) },
            modifier = Modifier.padding(
                top = if (showBottomBar) innerPadding.calculateTopPadding() else 0.dp,
                bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp
            )
        ) {
            // Tab 1: Arena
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
                arguments = listOf(navArgument("routineId") { type = NavType.StringType }),
                enterTransition = {
                    fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 8 }
                },
                exitTransition = {
                    fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 8 }
                }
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

            // Active Workout Nested Graph with smooth start/close transitions
            navigation(
                route = BeastModeRoutes.WORKOUT_GRAPH,
                startDestination = BeastModeRoutes.SESSION_HOME,
                arguments = listOf(navArgument("routineId") { type = NavType.StringType }),
                enterTransition = {
                    fadeIn(tween(260)) +
                        scaleIn(initialScale = 0.94f, animationSpec = tween(260)) +
                        slideInVertically(tween(260)) { it / 10 }
                },
                exitTransition = {
                    fadeOut(tween(200))
                },
                popExitTransition = {
                    fadeOut(tween(220)) +
                        scaleOut(targetScale = 0.95f, animationSpec = tween(220)) +
                        slideOutVertically(tween(220)) { it / 10 }
                }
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
                    arguments = listOf(navArgument("planKey") { type = NavType.StringType }),
                    enterTransition = {
                        fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))
                    },
                    popExitTransition = {
                        fadeOut(tween(200)) + scaleOut(targetScale = 0.96f, animationSpec = tween(200))
                    }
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

            // Finish Screen with celebration entrance transition
            composable(
                route = BeastModeRoutes.FINISH,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
                enterTransition = {
                    fadeIn(tween(300)) +
                        scaleIn(initialScale = 0.92f, animationSpec = tween(300)) +
                        slideInVertically(tween(300)) { it / 8 }
                },
                exitTransition = {
                    fadeOut(tween(220)) + scaleOut(targetScale = 0.96f, animationSpec = tween(220))
                }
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

/**
 * Custom 64.dp Bottom Navigation Bar with NO thick pill, displaying a subtle 3.dp top indicator line
 * and #FF6B00 icon/label on the active tab.
 */
@Composable
private fun BeastBottomNavigationBar(
    tabs: List<MainTabItem>,
    currentRoute: String?,
    onSelectTab: (String) -> Unit
) {
    Surface(
        color = SurfaceCard,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = SubtleBorder, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onSelectTab(tab.route) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Subtle 3.dp top orange indicator line
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                                .background(if (selected) BeastOrange else Color.Transparent)
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) BeastOrange else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) BeastOrange else TextSecondary,
                                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

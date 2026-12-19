package com.beastmode.gym.ui.navigation

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Bolt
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
import androidx.compose.ui.graphics.graphicsLayer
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
import com.beastmode.gym.ui.screens.evolution.EvolutionHistoryScreen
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
    const val EVOLUTION_HISTORY = "evolution_history"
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
            MainTabItem(BeastModeRoutes.HOME, "Arena", Icons.Rounded.Bolt),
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
            // Tab 1: Arena (with smooth re-entry from FinishScreen)
            composable(
                route = BeastModeRoutes.HOME,
                enterTransition = {
                    if (initialState.destination.route == BeastModeRoutes.FINISH) {
                        fadeIn(tween(280)) + slideInVertically(tween(280)) { -it / 12 }
                    } else {
                        fadeIn(tween(220))
                    }
                },
                popEnterTransition = {
                    fadeIn(tween(260)) + slideInVertically(tween(260)) { -it / 14 }
                }
            ) {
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

            // Tab 3: Evolución (Charts) + Dedicated Historial Screen
            composable(BeastModeRoutes.EVOLUTION) {
                val vm: EvolutionViewModel = viewModel(factory = EvolutionViewModel.factory(repository))
                EvolutionScreen(
                    viewModel = vm,
                    onOpenHistory = {
                        navController.navigate(BeastModeRoutes.EVOLUTION_HISTORY)
                    }
                )
            }

            composable(
                route = BeastModeRoutes.EVOLUTION_HISTORY,
                enterTransition = {
                    fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 5 }
                },
                exitTransition = {
                    fadeOut(tween(190)) + slideOutHorizontally(tween(190)) { it / 5 }
                },
                popExitTransition = {
                    fadeOut(tween(190)) + slideOutHorizontally(tween(190)) { it / 5 }
                }
            ) {
                val vm: EvolutionViewModel = viewModel(factory = EvolutionViewModel.factory(repository))
                EvolutionHistoryScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Tab 4: Ajustes
            composable(BeastModeRoutes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(repository))
                SettingsScreen(viewModel = vm)
            }

            // Active Workout Nested Graph with fluid Arena -> Session transition
            navigation(
                route = BeastModeRoutes.WORKOUT_GRAPH,
                startDestination = BeastModeRoutes.SESSION_HOME,
                arguments = listOf(navArgument("routineId") { type = NavType.StringType }),
                enterTransition = {
                    fadeIn(tween(240))
                },
                exitTransition = {
                    fadeOut(tween(200))
                },
                popExitTransition = {
                    fadeOut(tween(220)) +
                        scaleOut(targetScale = 0.96f, animationSpec = tween(220)) +
                        slideOutVertically(tween(220)) { it / 12 }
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
                        fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220))
                    },
                    popExitTransition = {
                        fadeOut(tween(190)) + scaleOut(targetScale = 0.97f, animationSpec = tween(190))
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

            // Finish Screen with smooth fade + slide entrance and smooth fadeOut + slide exit back to Arena
            composable(
                route = BeastModeRoutes.FINISH,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
                enterTransition = {
                    fadeIn(tween(300)) +
                        scaleIn(initialScale = 0.94f, animationSpec = tween(300)) +
                        slideInVertically(tween(300)) { it / 10 }
                },
                exitTransition = {
                    fadeOut(tween(260)) +
                        slideOutVertically(tween(260)) { it / 10 }
                },
                popExitTransition = {
                    fadeOut(tween(260)) +
                        slideOutVertically(tween(260)) { it / 10 }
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
 * Custom 64.dp Bottom Navigation Bar:
 * - Smooth sliding top 3.dp indicator line animated horizontally across tabs with animateDpAsState
 * - Subtle scale (1.0f -> 1.08f) on active tab icon & text
 */
@Composable
private fun BeastBottomNavigationBar(
    tabs: List<MainTabItem>,
    currentRoute: String?,
    onSelectTab: (String) -> Unit
) {
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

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

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                val tabWidth = maxWidth / tabs.size.coerceAtLeast(1)
                val indicatorWidth = 36.dp
                val targetIndicatorX = tabWidth * selectedIndex + (tabWidth - indicatorWidth) / 2
                val animatedIndicatorX by animateDpAsState(
                    targetValue = targetIndicatorX,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "bottomTabIndicatorOffset"
                )

                // Sliding 3.dp top orange indicator bar
                Box(
                    modifier = Modifier
                        .offset(x = animatedIndicatorX, y = 0.dp)
                        .width(indicatorWidth)
                        .height(3.dp)
                        .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                        .background(BeastOrange)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = index == selectedIndex
                        val interactionSource = remember { MutableInteractionSource() }
                        val tabScale by animateFloatAsState(
                            targetValue = if (selected) 1.08f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "bottomTabItemScale"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) { onSelectTab(tab.route) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.graphicsLayer {
                                    scaleX = tabScale
                                    scaleY = tabScale
                                }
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
                        }
                    }
                }
            }
        }
    }
}

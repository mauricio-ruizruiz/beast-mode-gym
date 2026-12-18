package com.beastmode.gym.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.beastmode.gym.domain.repository.BeastModeRepository
import com.beastmode.gym.ui.screens.equipment.EquipmentCatalogScreen
import com.beastmode.gym.ui.screens.equipment.EquipmentViewModel
import com.beastmode.gym.ui.screens.finish.FinishScreen
import com.beastmode.gym.ui.screens.finish.FinishViewModel
import com.beastmode.gym.ui.screens.home.HomeScreen
import com.beastmode.gym.ui.screens.home.HomeViewModel
import com.beastmode.gym.ui.screens.workout.WorkoutPlayerScreen
import com.beastmode.gym.ui.screens.workout.WorkoutViewModel
import com.beastmode.gym.ui.theme.BeastOrange
import com.beastmode.gym.ui.theme.ObsidianBlack
import com.beastmode.gym.ui.theme.SurfaceCard
import com.beastmode.gym.ui.theme.TextPrimary
import com.beastmode.gym.ui.theme.TextSecondary

object BeastModeRoutes {
    const val HOME = "home"
    const val EQUIPMENT = "equipment"
    const val WORKOUT = "workout/{routineId}"
    const val FINISH = "finish/{sessionId}"

    fun workout(routineId: String) = "workout/$routineId"
    fun finish(sessionId: Long) = "finish/$sessionId"
}

@Composable
fun BeastModeNavGraph(repository: BeastModeRepository) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute == BeastModeRoutes.HOME || currentRoute == BeastModeRoutes.EQUIPMENT

    Scaffold(
        containerColor = ObsidianBlack,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = SurfaceCard,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = currentRoute == BeastModeRoutes.HOME,
                        onClick = {
                            navController.navigate(BeastModeRoutes.HOME) {
                                popUpTo(BeastModeRoutes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.FitnessCenter,
                                contentDescription = "Entrenar"
                            )
                        },
                        label = { Text("Entrenar") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = ObsidianBlack,
                            selectedTextColor = BeastOrange,
                            indicatorColor = BeastOrange,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )

                    NavigationBarItem(
                        selected = currentRoute == BeastModeRoutes.EQUIPMENT,
                        onClick = {
                            navController.navigate(BeastModeRoutes.EQUIPMENT) {
                                popUpTo(BeastModeRoutes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = "Equipo"
                            )
                        },
                        label = { Text("Equipo") },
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
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BeastModeRoutes.HOME,
            modifier = Modifier.padding(
                top = if (showBottomBar) innerPadding.calculateTopPadding() else 0.dp,
                bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp
            )
        ) {
            composable(BeastModeRoutes.HOME) {
                val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory(repository))
                HomeScreen(
                    viewModel = vm,
                    onStartWorkout = { routineId ->
                        navController.navigate(BeastModeRoutes.workout(routineId))
                    }
                )
            }

            composable(BeastModeRoutes.EQUIPMENT) {
                val vm: EquipmentViewModel = viewModel(factory = EquipmentViewModel.factory(repository))
                EquipmentCatalogScreen(viewModel = vm)
            }

            composable(
                route = BeastModeRoutes.WORKOUT,
                arguments = listOf(navArgument("routineId") { type = NavType.StringType })
            ) { entry ->
                val routineId = entry.arguments?.getString("routineId").orEmpty()
                val vm: WorkoutViewModel = viewModel(
                    factory = WorkoutViewModel.factory(routineId, repository)
                )
                WorkoutPlayerScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToFinish = { sessionId ->
                        navController.navigate(BeastModeRoutes.finish(sessionId)) {
                            popUpTo(BeastModeRoutes.HOME) { inclusive = false }
                        }
                    }
                )
            }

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

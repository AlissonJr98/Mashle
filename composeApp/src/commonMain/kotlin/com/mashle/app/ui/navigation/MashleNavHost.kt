package com.mashle.app.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.mashle.app.domain.security.BiometricAuthController
import com.mashle.app.domain.security.UnavailableBiometricAuthController
import com.mashle.app.ui.history.HistoryScreen
import com.mashle.app.ui.home.HomeScreen
import com.mashle.app.ui.measurement.MeasurementEntryScreen
import com.mashle.app.ui.onboarding.OnboardingScreen
import com.mashle.app.ui.settings.SettingsScreen
import com.mashle.app.ui.weight.WeightEntryScreen

private data class BottomNavItem(
    val route: MashleRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(
        route = MashleRoute.Home,
        label = "Início",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    BottomNavItem(
        route = MashleRoute.History,
        label = "Histórico",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History
    ),
    BottomNavItem(
        route = MashleRoute.Settings,
        label = "Config.",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

/**
 * Controlador principal de navegação do Mashle.
 */
@Composable
fun MashleNavHost(
    startDestination: MashleRoute = MashleRoute.Home,
    biometricAuthController: BiometricAuthController = UnavailableBiometricAuthController
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val showBottomBar = bottomNavItems.any { item ->
        currentDestination?.hierarchy?.any { it.hasRoute(item.route::class) } == true
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        val isSelected = currentDestination?.hierarchy?.any {
                            it.hasRoute(item.route::class)
                        } == true

                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(text = item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable<MashleRoute.Onboarding> {
                OnboardingScreen(
                    onOnboardingCompleted = {
                        navController.navigate(MashleRoute.Home) {
                            popUpTo<MashleRoute.Onboarding> { inclusive = true }
                        }
                    }
                )
            }

            composable<MashleRoute.Home> {
                HomeScreen(
                    onAddWeightClick = {
                        navController.navigate(MashleRoute.AddWeight())
                    },
                    onAddMeasurementClick = {
                        navController.navigate(MashleRoute.AddMeasurement())
                    }
                )
            }

            composable<MashleRoute.History> {
                HistoryScreen(
                    onEditWeight = { entryId ->
                        navController.navigate(MashleRoute.AddWeight(entryId = entryId))
                    },
                    onEditMeasurement = { entryId ->
                        navController.navigate(MashleRoute.AddMeasurement(entryId = entryId))
                    },
                    onAddWeight = {
                        navController.navigate(MashleRoute.AddWeight())
                    },
                    onAddMeasurement = {
                        navController.navigate(MashleRoute.AddMeasurement())
                    }
                )
            }

            composable<MashleRoute.Settings> {
                SettingsScreen(
                    biometricAuthController = biometricAuthController,
                    onAllDataCleared = {
                        navController.navigate(MashleRoute.Onboarding) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable<MashleRoute.AddWeight> { entry ->
                val route = entry.toRoute<MashleRoute.AddWeight>()
                WeightEntryScreen(
                    entryId = route.entryId,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable<MashleRoute.AddMeasurement> { entry ->
                val route = entry.toRoute<MashleRoute.AddMeasurement>()
                MeasurementEntryScreen(
                    entryId = route.entryId,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}

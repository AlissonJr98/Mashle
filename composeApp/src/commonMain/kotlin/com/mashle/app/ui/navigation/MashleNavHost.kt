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
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.ui.screens.EntryPlaceholderScreen
import com.mashle.app.ui.screens.HistoryPlaceholderScreen
import com.mashle.app.ui.screens.HomePlaceholderScreen
import com.mashle.app.ui.screens.OnboardingPlaceholderScreen
import com.mashle.app.ui.screens.SettingsPlaceholderScreen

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
 *
 * Exibe a barra de navegação inferior apenas nas 3 abas principais (Início, Histórico e Config.)
 * e a oculta automaticamente em telas de formulário e no Onboarding.
 */
@Composable
fun MashleNavHost(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    startDestination: MashleRoute = MashleRoute.Home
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
                                    // Evita empilhar várias cópias da mesma aba no histórico do botão Voltar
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
                OnboardingPlaceholderScreen(
                    onFinishOnboarding = {
                        navController.navigate(MashleRoute.Home) {
                            popUpTo<MashleRoute.Onboarding> { inclusive = true }
                        }
                    }
                )
            }

            composable<MashleRoute.Home> {
                HomePlaceholderScreen(
                    onAddWeightClick = {
                        navController.navigate(MashleRoute.AddWeight())
                    },
                    onAddMeasurementClick = {
                        navController.navigate(MashleRoute.AddMeasurement())
                    },
                    onPreviewOnboardingClick = {
                        navController.navigate(MashleRoute.Onboarding)
                    }
                )
            }

            composable<MashleRoute.History> {
                HistoryPlaceholderScreen()
            }

            composable<MashleRoute.Settings> {
                SettingsPlaceholderScreen(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange
                )
            }

            composable<MashleRoute.AddWeight> { entry ->
                val route = entry.toRoute<MashleRoute.AddWeight>()
                val title = if (route.entryId == null) "Registrar Peso" else "Editar Peso"
                EntryPlaceholderScreen(
                    title = title,
                    description = "Na Etapa 4, este formulário permitirá lançar peso, data/hora e nota opcional com validação completa.",
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable<MashleRoute.AddMeasurement> { entry ->
                val route = entry.toRoute<MashleRoute.AddMeasurement>()
                val title = if (route.entryId == null) "Registrar Medidas" else "Editar Medidas"
                EntryPlaceholderScreen(
                    title = title,
                    description = "Na Etapa 5, aqui você registrará cintura, quadril, peito, braço, coxa e pescoço.",
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}

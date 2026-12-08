package com.mashle.app.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.mashle.app.domain.export.CsvFilePickerController
import com.mashle.app.domain.export.UnavailableCsvFilePickerController
import com.mashle.app.domain.health.HealthConnectController
import com.mashle.app.domain.health.UnavailableHealthConnectController
import com.mashle.app.domain.media.PhotoPickerController
import com.mashle.app.domain.media.UnavailablePhotoPickerController
import com.mashle.app.domain.reminder.GrantedNotificationPermissionController
import com.mashle.app.domain.reminder.NotificationPermissionController
import com.mashle.app.domain.security.BiometricAuthController
import com.mashle.app.domain.security.GoogleSignInController
import com.mashle.app.domain.security.UnavailableBiometricAuthController
import com.mashle.app.domain.security.UnavailableGoogleSignInController
import com.mashle.app.ui.auth.AuthScreen
import com.mashle.app.ui.friends.FriendsScreen
import com.mashle.app.ui.history.HistoryScreen
import com.mashle.app.ui.home.HomeScreen
import com.mashle.app.ui.measurement.MeasurementEntryScreen
import com.mashle.app.ui.onboarding.OnboardingScreen
import com.mashle.app.ui.photos.ProgressPhotosScreen
import com.mashle.app.ui.profile.ProfileScreen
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
        route = MashleRoute.Friends,
        label = "Amigos",
        selectedIcon = Icons.Filled.Group,
        unselectedIcon = Icons.Outlined.Group
    ),
    BottomNavItem(
        route = MashleRoute.Profile,
        label = "Perfil",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person
    ),
    BottomNavItem(
        route = MashleRoute.Settings,
        label = "Config.",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

/**
 * Controlador principal de navegação do Mashle com transições suaves e barra inferior moderna.
 */
@Composable
fun MashleNavHost(
    startDestination: MashleRoute = MashleRoute.Auth,
    onboardingCompleted: Boolean = false,
    pendingFriendRequestsCount: Int = 0,
    openAddWeightTrigger: Int = 0,
    openAddMeasurementTrigger: Int = 0,
    biometricAuthController: BiometricAuthController = UnavailableBiometricAuthController,
    googleSignInController: GoogleSignInController = UnavailableGoogleSignInController,
    notificationPermissionController: NotificationPermissionController = GrantedNotificationPermissionController,
    csvFilePickerController: CsvFilePickerController = UnavailableCsvFilePickerController,
    photoPickerController: PhotoPickerController = UnavailablePhotoPickerController,
    healthConnectController: HealthConnectController = UnavailableHealthConnectController
) {
    val navController = rememberNavController()

    // Atalho de 1 toque vindo do botão "+" do Widget Android ou App Shortcut
    LaunchedEffect(openAddWeightTrigger) {
        if (openAddWeightTrigger > 0) {
            navController.navigate(MashleRoute.AddWeight()) {
                launchSingleTop = true
            }
        }
    }

    // Atalho de 1 toque vindo do App Shortcut "Registrar medidas"
    LaunchedEffect(openAddMeasurementTrigger) {
        if (openAddMeasurementTrigger > 0) {
            navController.navigate(MashleRoute.AddMeasurement()) {
                launchSingleTop = true
            }
        }
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val showBottomBar = bottomNavItems.any { item ->
        currentDestination?.hierarchy?.any { it.hasRoute(item.route::class) } == true
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    ),
                    tonalElevation = 4.dp
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 0.dp
                    ) {
                        bottomNavItems.forEach { item ->
                            val isSelected = currentDestination?.hierarchy?.any {
                                it.hasRoute(item.route::class)
                            } == true

                            val iconScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.14f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "nav_icon_scale_${item.label}"
                            )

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
                                    val showFriendsBadge = item.route == MashleRoute.Friends && pendingFriendRequestsCount > 0
                                    BadgedBox(
                                        badge = {
                                            if (showFriendsBadge) {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.error,
                                                    contentColor = MaterialTheme.colorScheme.onError
                                                ) {
                                                    Text(
                                                        text = if (pendingFriendRequestsCount > 9) "9+" else pendingFriendRequestsCount.toString()
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label,
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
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
                .padding(innerPadding),
            enterTransition = {
                fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.985f, animationSpec = tween(240, easing = FastOutSlowInEasing))
            },
            exitTransition = {
                fadeOut(tween(180, easing = FastOutSlowInEasing))
            },
            popEnterTransition = {
                fadeIn(tween(220, easing = FastOutSlowInEasing))
            },
            popExitTransition = {
                fadeOut(tween(180, easing = FastOutSlowInEasing))
            }
        ) {
            composable<MashleRoute.Auth> {
                AuthScreen(
                    googleSignInController = googleSignInController,
                    onAuthSuccess = { hasCompletedOnboarding ->
                        val next = if (hasCompletedOnboarding || onboardingCompleted) {
                            MashleRoute.Home
                        } else {
                            MashleRoute.Onboarding
                        }
                        navController.navigate(next) {
                            popUpTo<MashleRoute.Auth> { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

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
                    },
                    onOpenProgressPhotosClick = {
                        navController.navigate(MashleRoute.ProgressPhotos)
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

            composable<MashleRoute.Friends> {
                FriendsScreen(
                    onGoToProfileClick = {
                        navController.navigate(MashleRoute.Profile) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable<MashleRoute.Profile> {
                ProfileScreen()
            }

            composable<MashleRoute.Settings> {
                SettingsScreen(
                    biometricAuthController = biometricAuthController,
                    notificationPermissionController = notificationPermissionController,
                    csvFilePickerController = csvFilePickerController,
                    healthConnectController = healthConnectController,
                    onSignedOut = {
                        navController.navigate(MashleRoute.Auth) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onAccountDeleted = {
                        navController.navigate(MashleRoute.Auth) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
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

            composable<MashleRoute.ProgressPhotos> {
                ProgressPhotosScreen(
                    photoPickerController = photoPickerController,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}

package com.mashle.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.ui.navigation.MashleNavHost
import com.mashle.app.ui.navigation.MashleRoute
import com.mashle.app.ui.theme.MashleTheme
import com.mashle.app.ui.theme.ThemeViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Ponto de entrada visual compartilhado do aplicativo Mashle.
 */
@Composable
fun App(
    themeViewModel: ThemeViewModel = koinViewModel(),
    overlay: @Composable () -> Unit = {}
) {
    val preferences by themeViewModel.preferences.collectAsStateWithLifecycle()
    val userProfile by themeViewModel.userProfile.collectAsStateWithLifecycle()
    val latestWeight by themeViewModel.latestWeight.collectAsStateWithLifecycle()
    val latestMeasurement by themeViewModel.latestMeasurement.collectAsStateWithLifecycle()

    val initialRoute = remember {
        if (preferences.onboardingCompleted) MashleRoute.Home else MashleRoute.Onboarding
    }

    MashleTheme(themeMode = preferences.themeMode) {
        MashleNavHost(
            preferences = preferences,
            userProfile = userProfile,
            latestWeight = latestWeight,
            latestMeasurement = latestMeasurement,
            onThemeModeChange = themeViewModel::setThemeMode,
            startDestination = initialRoute
        )
        overlay()
    }
}

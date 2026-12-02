package com.mashle.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.security.BiometricAuthController
import com.mashle.app.domain.security.UnavailableBiometricAuthController
import com.mashle.app.ui.navigation.MashleNavHost
import com.mashle.app.ui.navigation.MashleRoute
import com.mashle.app.ui.security.AppLockScreen
import com.mashle.app.ui.theme.MashleTheme
import com.mashle.app.ui.theme.ThemeViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Ponto de entrada visual compartilhado do aplicativo Mashle.
 */
@Composable
fun App(
    themeViewModel: ThemeViewModel = koinViewModel(),
    biometricAuthController: BiometricAuthController = UnavailableBiometricAuthController,
    isLocked: Boolean = false,
    lockErrorMessage: String? = null,
    onUnlockClick: () -> Unit = {},
    overlay: @Composable () -> Unit = {}
) {
    val preferences by themeViewModel.preferences.collectAsStateWithLifecycle()

    val initialRoute = remember {
        if (preferences.onboardingCompleted) MashleRoute.Home else MashleRoute.Onboarding
    }

    MashleTheme(themeMode = preferences.themeMode) {
        if (isLocked) {
            AppLockScreen(
                errorMessage = lockErrorMessage,
                onUnlockClick = onUnlockClick
            )
        } else {
            MashleNavHost(
                startDestination = initialRoute,
                biometricAuthController = biometricAuthController
            )
            overlay()
        }
    }
}

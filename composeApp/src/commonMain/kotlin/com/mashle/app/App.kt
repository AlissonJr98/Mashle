package com.mashle.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.security.BiometricAuthController
import com.mashle.app.domain.security.GoogleSignInController
import com.mashle.app.domain.security.UnavailableBiometricAuthController
import com.mashle.app.domain.security.UnavailableGoogleSignInController
import com.mashle.app.ui.navigation.MashleNavHost
import com.mashle.app.ui.navigation.MashleRoute
import com.mashle.app.ui.security.AppLockScreen
import com.mashle.app.ui.theme.MashleTheme
import com.mashle.app.ui.theme.ThemeViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Ponto de entrada visual compartilhado do aplicativo Mashle.
 *
 * Login obrigatório:
 * - Se não houver sessão ativa no Firebase Auth -> abre Auth.
 * - Se estiver logado e sem onboarding concluído -> abre Onboarding.
 * - Se estiver logado e com onboarding concluído -> abre Início.
 */
@Composable
fun App(
    themeViewModel: ThemeViewModel = koinViewModel(),
    biometricAuthController: BiometricAuthController = UnavailableBiometricAuthController,
    googleSignInController: GoogleSignInController = UnavailableGoogleSignInController,
    isLocked: Boolean = false,
    lockErrorMessage: String? = null,
    onUnlockClick: () -> Unit = {},
    overlay: @Composable () -> Unit = {}
) {
    val preferences by themeViewModel.preferences.collectAsStateWithLifecycle()
    val currentUser by themeViewModel.currentUser.collectAsStateWithLifecycle()

    val initialRoute = remember {
        when {
            currentUser == null -> MashleRoute.Auth
            !preferences.onboardingCompleted -> MashleRoute.Onboarding
            else -> MashleRoute.Home
        }
    }

    MashleTheme(themeMode = preferences.themeMode) {
        if (isLocked && currentUser != null) {
            AppLockScreen(
                errorMessage = lockErrorMessage,
                onUnlockClick = onUnlockClick
            )
        } else {
            MashleNavHost(
                startDestination = initialRoute,
                onboardingCompleted = preferences.onboardingCompleted,
                biometricAuthController = biometricAuthController,
                googleSignInController = googleSignInController
            )
            overlay()
        }
    }
}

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
 *
 * - Decide automaticamente se abre no Onboarding (primeiro acesso) ou no Início.
 * - Aplica o tema Material 3 escolhido pelo usuário (Claro, Escuro ou Sistema).
 * - Permite injetar sobreposições específicas de plataforma dentro do tema (como o diálogo
 *   de atualização exclusivo de builds de teste).
 */
@Composable
fun App(
    themeViewModel: ThemeViewModel = koinViewModel(),
    overlay: @Composable () -> Unit = {}
) {
    val preferences by themeViewModel.preferences.collectAsStateWithLifecycle()
    val userProfile by themeViewModel.userProfile.collectAsStateWithLifecycle()

    // Define a rota inicial apenas na abertura (a transição pós-onboarding ocorre pelo NavController)
    val initialRoute = remember {
        if (preferences.onboardingCompleted) MashleRoute.Home else MashleRoute.Onboarding
    }

    MashleTheme(themeMode = preferences.themeMode) {
        MashleNavHost(
            preferences = preferences,
            userProfile = userProfile,
            onThemeModeChange = themeViewModel::setThemeMode,
            startDestination = initialRoute
        )
        overlay()
    }
}

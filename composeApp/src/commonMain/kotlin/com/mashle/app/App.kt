package com.mashle.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.ui.navigation.MashleNavHost
import com.mashle.app.ui.theme.MashleTheme
import com.mashle.app.ui.theme.ThemeViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Ponto de entrada visual compartilhado do aplicativo Mashle.
 *
 * O Koin é inicializado uma única vez na classe Application (Android) ou no boot do iOS,
 * garantindo que girar a tela nunca recrie o banco de dados nem perca dependências.
 */
@Composable
fun App(
    themeViewModel: ThemeViewModel = koinViewModel()
) {
    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()

    MashleTheme(themeMode = themeMode) {
        MashleNavHost(
            themeMode = themeMode,
            onThemeModeChange = themeViewModel::setThemeMode
        )
    }
}

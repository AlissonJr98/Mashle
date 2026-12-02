package com.mashle.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.di.appModule
import com.mashle.app.ui.navigation.MashleNavHost
import com.mashle.app.ui.theme.MashleTheme
import com.mashle.app.ui.theme.ThemeViewModel
import org.koin.compose.KoinApplication
import org.koin.compose.viewmodel.koinViewModel
import org.koin.dsl.koinConfiguration

/**
 * Ponto de entrada visual compartilhado do aplicativo Mashle.
 *
 * 1) Inicia o Koin (injeção de dependências) com os módulos compartilhados.
 * 2) Observa o tema atual (Claro, Escuro ou Sistema) via ThemeViewModel.
 * 3) Renderiza o MashleTheme (Material 3) envolvendo toda a navegação do app.
 */
@Composable
fun App() {
    KoinApplication(
        configuration = koinConfiguration {
            modules(appModule)
        }
    ) {
        MashleRoot()
    }
}

@Composable
private fun MashleRoot(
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

package com.mashle.app.android.update

import androidx.compose.runtime.Composable

/**
 * No build de produção (release), não há verificador de atualizações nem código de rede,
 * preservando o aplicativo 100% local e sem permissão de internet.
 */
@Composable
fun DebugUpdateDialog() {
    // Intencionalmente vazio no build release.
}

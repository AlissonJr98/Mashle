package com.mashle.app.ui.theme

import androidx.lifecycle.ViewModel
import com.mashle.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel responsável pelo estado do tema (Claro, Escuro ou Sistema).
 *
 * Nesta Etapa 1 o valor fica apenas em memória para podermos testar a troca de tema ao vivo.
 * Na Etapa 2 vamos conectá-lo ao multiplatform-settings para lembrar a escolha ao reabrir o app.
 */
class ThemeViewModel : ViewModel() {

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
    }
}

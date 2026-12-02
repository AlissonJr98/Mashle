package com.mashle.app.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.repository.WeightRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel global do aplicativo para tema, preferências (unidades/onboarding),
 * perfil atual e resumo rápido do último peso (enquanto a tela inicial completa chega na Etapa 6).
 */
class ThemeViewModel(
    private val preferencesRepository: PreferencesRepository,
    userProfileRepository: UserProfileRepository,
    weightRepository: WeightRepository
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository
        .observePreferences()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = preferencesRepository.getPreferences()
        )

    val userProfile: StateFlow<UserProfile?> = userProfileRepository
        .observeProfile()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val latestWeight: StateFlow<WeightEntry?> = weightRepository
        .observeAll()
        .map { it.firstOrNull() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    fun setThemeMode(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }
}

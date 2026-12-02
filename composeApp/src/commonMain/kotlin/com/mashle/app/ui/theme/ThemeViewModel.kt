package com.mashle.app.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel global do aplicativo para tema, preferências (unidades/onboarding) e perfil atual.
 */
class ThemeViewModel(
    private val preferencesRepository: PreferencesRepository,
    userProfileRepository: UserProfileRepository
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

    fun setThemeMode(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }
}

package com.mashle.app.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.AuthUser
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel global de preferências de tema, estado de onboarding, sessão autenticada
 * e sincronização silenciosa inicial quando o usuário já está logado.
 */
class ThemeViewModel(
    private val preferencesRepository: PreferencesRepository,
    authRepository: AuthRepository,
    cloudSyncRepository: CloudSyncRepository
) : ViewModel() {

    init {
        if (authRepository.getCurrentUser() != null) {
            viewModelScope.launch {
                cloudSyncRepository.syncAll()
            }
        }
    }

    val preferences: StateFlow<AppPreferences> = preferencesRepository
        .observePreferences()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = preferencesRepository.getPreferences()
        )

    val currentUser: StateFlow<AuthUser?> = authRepository
        .observeCurrentUser()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = authRepository.getCurrentUser()
        )

    fun setThemeMode(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }
}

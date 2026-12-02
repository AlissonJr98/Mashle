package com.mashle.app.data.repository

import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.repository.PreferencesRepository
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Implementação de preferências simples usando multiplatform-settings.
 *
 * SEGURANÇA: armazena somente escolhas de interface e comportamento (tema, unidades e flags).
 * Nenhum dado corporal ou pessoal é salvo aqui.
 */
class MultiplatformPreferencesRepository(
    private val settings: Settings
) : PreferencesRepository {

    private val _preferences = MutableStateFlow(readPreferences())

    override fun observePreferences(): Flow<AppPreferences> = _preferences.asStateFlow()

    override fun getPreferences(): AppPreferences = _preferences.value

    override fun setThemeMode(mode: ThemeMode) {
        settings.putString(KEY_THEME_MODE, mode.name)
        _preferences.value = _preferences.value.copy(themeMode = mode)
    }

    override fun setWeightUnit(unit: WeightUnit) {
        settings.putString(KEY_WEIGHT_UNIT, unit.name)
        _preferences.value = _preferences.value.copy(weightUnit = unit)
    }

    override fun setLengthUnit(unit: LengthUnit) {
        settings.putString(KEY_LENGTH_UNIT, unit.name)
        _preferences.value = _preferences.value.copy(lengthUnit = unit)
    }

    override fun setOnboardingCompleted(completed: Boolean) {
        settings.putBoolean(KEY_ONBOARDING_COMPLETED, completed)
        _preferences.value = _preferences.value.copy(onboardingCompleted = completed)
    }

    override fun setBiometricLockEnabled(enabled: Boolean) {
        settings.putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, enabled)
        _preferences.value = _preferences.value.copy(biometricLockEnabled = enabled)
    }

    override fun clearAll() {
        settings.clear()
        _preferences.value = AppPreferences()
    }

    private fun readPreferences(): AppPreferences {
        val themeName = settings.getStringOrNull(KEY_THEME_MODE)
        val weightName = settings.getStringOrNull(KEY_WEIGHT_UNIT)
        val lengthName = settings.getStringOrNull(KEY_LENGTH_UNIT)

        return AppPreferences(
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM,
            weightUnit = WeightUnit.entries.firstOrNull { it.name == weightName } ?: WeightUnit.KG,
            lengthUnit = LengthUnit.entries.firstOrNull { it.name == lengthName } ?: LengthUnit.CM,
            onboardingCompleted = settings.getBoolean(KEY_ONBOARDING_COMPLETED, false),
            biometricLockEnabled = settings.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false)
        )
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_WEIGHT_UNIT = "weight_unit"
        const val KEY_LENGTH_UNIT = "length_unit"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"
    }
}

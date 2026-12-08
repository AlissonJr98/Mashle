package com.mashle.app.domain.repository

import com.mashle.app.domain.model.ActivityLevel
import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow

/**
 * Contrato para preferências simples e NÃO SENSÍVEIS do app (tema, unidades, lembretes e flags).
 */
interface PreferencesRepository {
    fun observePreferences(): Flow<AppPreferences>
    fun getPreferences(): AppPreferences
    fun setThemeMode(mode: ThemeMode)
    fun setWeightUnit(unit: WeightUnit)
    fun setLengthUnit(unit: LengthUnit)
    fun setOnboardingCompleted(completed: Boolean)
    fun setBiometricLockEnabled(enabled: Boolean)
    fun setDiscreteModeEnabled(enabled: Boolean)
    fun setReminderConfig(enabled: Boolean, hour: Int, minute: Int, daysOfWeek: Set<Int>)
    fun setReminderSkipIfLoggedToday(enabled: Boolean)
    fun markWeightLoggedDateIso(dateIso: String)
    fun markAchievementsSeen(ids: Set<String>)
    fun addWaterIntakeMl(deltaMl: Int, todayDateBr: String)
    fun setActivityLevel(level: ActivityLevel)
    fun toggleWorkoutDate(dateIso: String)
    fun markHydrationGoalDate(dateIso: String, reached: Boolean)
    fun clearAll()
}

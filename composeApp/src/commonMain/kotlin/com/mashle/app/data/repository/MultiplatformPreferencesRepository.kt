package com.mashle.app.data.repository

import com.mashle.app.domain.model.ActivityLevel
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
 * SEGURANÇA: armazena somente escolhas de interface, lembretes e flags (nenhum dado pessoal).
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

    override fun setDiscreteModeEnabled(enabled: Boolean) {
        settings.putBoolean(KEY_DISCRETE_MODE, enabled)
        _preferences.value = _preferences.value.copy(discreteModeEnabled = enabled)
    }

    override fun setReminderConfig(enabled: Boolean, hour: Int, minute: Int, daysOfWeek: Set<Int>) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val safeDays = daysOfWeek.filter { it in 1..7 }.toSet().ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }
        settings.putBoolean(KEY_REMINDER_ENABLED, enabled)
        settings.putInt(KEY_REMINDER_HOUR, safeHour)
        settings.putInt(KEY_REMINDER_MINUTE, safeMinute)
        settings.putString(KEY_REMINDER_DAYS, safeDays.sorted().joinToString(","))
        _preferences.value = _preferences.value.copy(
            reminderEnabled = enabled,
            reminderHour = safeHour,
            reminderMinute = safeMinute,
            reminderDaysOfWeek = safeDays
        )
    }

    override fun setReminderSkipIfLoggedToday(enabled: Boolean) {
        settings.putBoolean(KEY_REMINDER_SKIP_IF_LOGGED, enabled)
        _preferences.value = _preferences.value.copy(reminderSkipIfLoggedToday = enabled)
    }

    override fun markWeightLoggedDateIso(dateIso: String) {
        val clean = dateIso.trim()
        if (clean.length != 10) return
        val existing = _preferences.value.lastWeightLoggedDateIso
        if (existing.isNotEmpty() && clean < existing) return
        settings.putString(KEY_LAST_WEIGHT_LOGGED_DATE, clean)
        _preferences.value = _preferences.value.copy(lastWeightLoggedDateIso = clean)
    }

    override fun markAchievementsSeen(ids: Set<String>) {
        val merged = (_preferences.value.seenAchievementIds + ids).sorted()
        settings.putString(KEY_SEEN_ACHIEVEMENTS, merged.joinToString(","))
        settings.putBoolean(KEY_SEEN_ACHIEVEMENTS_INIT, true)
        _preferences.value = _preferences.value.copy(
            seenAchievementIds = merged.toSet(),
            seenAchievementsInitialized = true
        )
    }

    override fun addWaterIntakeMl(deltaMl: Int, todayDateBr: String) {
        val current = _preferences.value
        val baseMl = if (current.waterIntakeDateBr == todayDateBr) current.waterIntakeMl else 0
        val updatedMl = (baseMl + deltaMl).coerceIn(0, 10_000)
        settings.putString(KEY_WATER_DATE, todayDateBr)
        settings.putInt(KEY_WATER_ML, updatedMl)
        _preferences.value = current.copy(
            waterIntakeDateBr = todayDateBr,
            waterIntakeMl = updatedMl
        )
    }

    override fun setActivityLevel(level: ActivityLevel) {
        settings.putString(KEY_ACTIVITY_LEVEL, level.name)
        _preferences.value = _preferences.value.copy(activityLevel = level)
    }

    override fun toggleWorkoutDate(dateIso: String) {
        val clean = dateIso.trim()
        if (clean.length != 10) return
        val current = _preferences.value.workoutDatesIso
        val updated = if (clean in current) {
            current - clean
        } else {
            (current + clean).sorted().takeLast(365).toSet()
        }
        settings.putString(KEY_WORKOUT_DATES, updated.sorted().joinToString(","))
        _preferences.value = _preferences.value.copy(workoutDatesIso = updated)
    }

    override fun markHydrationGoalDate(dateIso: String, reached: Boolean) {
        val clean = dateIso.trim()
        if (clean.length != 10) return
        val current = _preferences.value.hydrationGoalDatesIso
        val updated = if (reached) {
            (current + clean).sorted().takeLast(365).toSet()
        } else {
            current - clean
        }
        if (updated == current) return
        settings.putString(KEY_HYDRATION_GOAL_DATES, updated.sorted().joinToString(","))
        _preferences.value = _preferences.value.copy(hydrationGoalDatesIso = updated)
    }

    override fun clearAll() {
        settings.clear()
        _preferences.value = AppPreferences()
    }

    private fun readPreferences(): AppPreferences {
        val themeName = settings.getStringOrNull(KEY_THEME_MODE)
        val weightName = settings.getStringOrNull(KEY_WEIGHT_UNIT)
        val lengthName = settings.getStringOrNull(KEY_LENGTH_UNIT)
        val activityName = settings.getStringOrNull(KEY_ACTIVITY_LEVEL)
        val rawDays = settings.getStringOrNull(KEY_REMINDER_DAYS)
        val parsedDays = rawDays
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it in 1..7 }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: setOf(1, 2, 3, 4, 5, 6, 7)

        val rawSeen = settings.getStringOrNull(KEY_SEEN_ACHIEVEMENTS)
        val seenIds = rawSeen
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()

        val workoutDates = parseIsoDateSet(settings.getStringOrNull(KEY_WORKOUT_DATES))
        val hydrationDates = parseIsoDateSet(settings.getStringOrNull(KEY_HYDRATION_GOAL_DATES))

        return AppPreferences(
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM,
            weightUnit = WeightUnit.entries.firstOrNull { it.name == weightName } ?: WeightUnit.KG,
            lengthUnit = LengthUnit.entries.firstOrNull { it.name == lengthName } ?: LengthUnit.CM,
            onboardingCompleted = settings.getBoolean(KEY_ONBOARDING_COMPLETED, false),
            biometricLockEnabled = settings.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false),
            discreteModeEnabled = settings.getBoolean(KEY_DISCRETE_MODE, false),
            reminderEnabled = settings.getBoolean(KEY_REMINDER_ENABLED, false),
            reminderHour = settings.getInt(KEY_REMINDER_HOUR, 8).coerceIn(0, 23),
            reminderMinute = settings.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59),
            reminderDaysOfWeek = parsedDays,
            reminderSkipIfLoggedToday = settings.getBoolean(KEY_REMINDER_SKIP_IF_LOGGED, true),
            lastWeightLoggedDateIso = settings.getString(KEY_LAST_WEIGHT_LOGGED_DATE, ""),
            seenAchievementIds = seenIds,
            seenAchievementsInitialized = settings.getBoolean(KEY_SEEN_ACHIEVEMENTS_INIT, false),
            waterIntakeDateBr = settings.getString(KEY_WATER_DATE, ""),
            waterIntakeMl = settings.getInt(KEY_WATER_ML, 0).coerceIn(0, 10_000),
            activityLevel = ActivityLevel.entries.firstOrNull { it.name == activityName } ?: ActivityLevel.MODERATE,
            workoutDatesIso = workoutDates,
            hydrationGoalDatesIso = hydrationDates
        )
    }

    private fun parseIsoDateSet(raw: String?): Set<String> =
        raw?.split(",")
            ?.map { it.trim() }
            ?.filter { it.length == 10 }
            ?.toSet()
            ?: emptySet()

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_WEIGHT_UNIT = "weight_unit"
        const val KEY_LENGTH_UNIT = "length_unit"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"
        const val KEY_DISCRETE_MODE = "discrete_mode_enabled"
        const val KEY_REMINDER_ENABLED = "reminder_enabled"
        const val KEY_REMINDER_HOUR = "reminder_hour"
        const val KEY_REMINDER_MINUTE = "reminder_minute"
        const val KEY_REMINDER_DAYS = "reminder_days"
        const val KEY_REMINDER_SKIP_IF_LOGGED = "reminder_skip_if_logged"
        const val KEY_LAST_WEIGHT_LOGGED_DATE = "last_weight_logged_date_iso"
        const val KEY_SEEN_ACHIEVEMENTS = "seen_achievements"
        const val KEY_SEEN_ACHIEVEMENTS_INIT = "seen_achievements_init"
        const val KEY_WATER_DATE = "water_intake_date"
        const val KEY_WATER_ML = "water_intake_ml"
        const val KEY_ACTIVITY_LEVEL = "activity_level"
        const val KEY_WORKOUT_DATES = "workout_dates_iso"
        const val KEY_HYDRATION_GOAL_DATES = "hydration_goal_dates_iso"
    }
}

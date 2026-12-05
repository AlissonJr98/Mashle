package com.mashle.app.data.repository

import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.ThemeMode
import com.mashle.app.domain.model.WeightUnit
import com.russhwolf.settings.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Testa a persistência e limpeza das preferências simples (não sensíveis)
 * usando um armazenamento em memória (sem precisar de celular ou emulador).
 */
class PreferencesRepositoryTest {

    @Test
    fun valoresPadraoSaoSegurosEMetricos() {
        val repository = MultiplatformPreferencesRepository(FakeSettings())
        val prefs = repository.getPreferences()

        assertEquals(ThemeMode.SYSTEM, prefs.themeMode)
        assertEquals(WeightUnit.KG, prefs.weightUnit)
        assertEquals(LengthUnit.CM, prefs.lengthUnit)
        assertFalse(prefs.onboardingCompleted)
        assertFalse(prefs.biometricLockEnabled)
    }

    @Test
    fun salvaELimpaPreferenciasCorretamente() {
        val backingSettings = FakeSettings()
        val repository = MultiplatformPreferencesRepository(backingSettings)

        repository.setThemeMode(ThemeMode.DARK)
        repository.setWeightUnit(WeightUnit.LB)
        repository.setLengthUnit(LengthUnit.IN)
        repository.setOnboardingCompleted(true)
        repository.setBiometricLockEnabled(true)
        repository.setDiscreteModeEnabled(true)
        repository.setReminderConfig(enabled = true, hour = 19, minute = 30, daysOfWeek = setOf(2, 4, 6))
        repository.markAchievementsSeen(setOf("FIRST_WEIGHT", "STREAK_7"))
        repository.addWaterIntakeMl(250, "05/12/2026")
        repository.addWaterIntakeMl(500, "05/12/2026")

        // Simula reabrir o app lendo novamente das preferências salvas
        val reopened = MultiplatformPreferencesRepository(backingSettings).getPreferences()
        assertEquals(ThemeMode.DARK, reopened.themeMode)
        assertEquals(WeightUnit.LB, reopened.weightUnit)
        assertEquals(LengthUnit.IN, reopened.lengthUnit)
        assertTrue(reopened.onboardingCompleted)
        assertTrue(reopened.biometricLockEnabled)
        assertTrue(reopened.discreteModeEnabled)
        assertTrue(reopened.reminderEnabled)
        assertEquals(19, reopened.reminderHour)
        assertEquals(30, reopened.reminderMinute)
        assertEquals(setOf(2, 4, 6), reopened.reminderDaysOfWeek)
        assertTrue(reopened.seenAchievementsInitialized)
        assertEquals(setOf("FIRST_WEIGHT", "STREAK_7"), reopened.seenAchievementIds)
        assertEquals(750, reopened.waterIntakeMl)
        assertEquals("05/12/2026", reopened.waterIntakeDateBr)

        // Novo dia zera automaticamente e soma apenas o novo volume
        repository.addWaterIntakeMl(250, "06/12/2026")
        assertEquals(250, repository.getPreferences().waterIntakeMl)

        // Apagar tudo volta ao estado inicial limpo
        repository.clearAll()
        val afterClear = repository.getPreferences()
        assertEquals(ThemeMode.SYSTEM, afterClear.themeMode)
        assertEquals(WeightUnit.KG, afterClear.weightUnit)
        assertFalse(afterClear.onboardingCompleted)
    }
}

/**
 * Implementação simples em memória de Settings apenas para testes unitários.
 */
private class FakeSettings : Settings {
    private val map = mutableMapOf<String, Any>()

    override val keys: Set<String> get() = map.keys
    override val size: Int get() = map.size
    override fun clear() = map.clear()
    override fun remove(key: String) { map.remove(key) }
    override fun hasKey(key: String): Boolean = map.containsKey(key)

    override fun putInt(key: String, value: Int) { map[key] = value }
    override fun getInt(key: String, defaultValue: Int): Int = map[key] as? Int ?: defaultValue
    override fun getIntOrNull(key: String): Int? = map[key] as? Int

    override fun putLong(key: String, value: Long) { map[key] = value }
    override fun getLong(key: String, defaultValue: Long): Long = map[key] as? Long ?: defaultValue
    override fun getLongOrNull(key: String): Long? = map[key] as? Long

    override fun putString(key: String, value: String) { map[key] = value }
    override fun getString(key: String, defaultValue: String): String = map[key] as? String ?: defaultValue
    override fun getStringOrNull(key: String): String? = map[key] as? String

    override fun putFloat(key: String, value: Float) { map[key] = value }
    override fun getFloat(key: String, defaultValue: Float): Float = map[key] as? Float ?: defaultValue
    override fun getFloatOrNull(key: String): Float? = map[key] as? Float

    override fun putDouble(key: String, value: Double) { map[key] = value }
    override fun getDouble(key: String, defaultValue: Double): Double = map[key] as? Double ?: defaultValue
    override fun getDoubleOrNull(key: String): Double? = map[key] as? Double

    override fun putBoolean(key: String, value: Boolean) { map[key] = value }
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = map[key] as? Boolean ?: defaultValue
    override fun getBooleanOrNull(key: String): Boolean? = map[key] as? Boolean
}

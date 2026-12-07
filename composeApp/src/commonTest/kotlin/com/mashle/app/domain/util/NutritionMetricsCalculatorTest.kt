package com.mashle.app.domain.util

import com.mashle.app.domain.model.ActivityLevel
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.UserProfile
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NutritionMetricsCalculatorTest {

    private val today = LocalDate(2026, 12, 7)

    @Test
    fun `calcula idade corretamente antes e depois do aniversario`() {
        assertEquals(28, NutritionMetricsCalculator.calculateAgeYears("1998-05-14", today))
        assertEquals(27, NutritionMetricsCalculator.calculateAgeYears("1998-12-20", today))
        assertNull(NutritionMetricsCalculator.calculateAgeYears("data-invalida", today))
        assertNull(NutritionMetricsCalculator.calculateAgeYears("2030-01-01", today))
    }

    @Test
    fun `calcula TMB TDEE deficit e proteina para homem`() {
        val profile = UserProfile(
            name = "Alisson",
            birthDateIso = "1998-05-14", // 28 anos
            sex = Sex.MALE,
            heightCm = 178.0,
            targetWeightKg = 75.0
        )

        val result = NutritionMetricsCalculator.calculateNutritionEstimate(
            profile = profile,
            currentWeightKg = 85.0,
            activityLevel = ActivityLevel.MODERATE,
            today = today
        )

        assertNotNull(result)
        // Mifflin-St Jeor: 10*85 + 6.25*178 - 5*28 + 5 = 850 + 1112.5 - 140 + 5 = 1827.5 -> 1828
        assertEquals(1828, result.bmrKcal)
        assertEquals(2833, result.tdeeKcal)
        assertEquals(NutritionGoalMode.DEFICIT, result.goalMode)
        assertEquals(2433, result.suggestedCaloriesKcal)
        // Proteína em déficit usa o menor peso (75 kg) * 1.8 = 135g
        assertEquals(135, result.proteinGramsPerDay)
    }

    @Test
    fun `respeita piso seguro de calorias para mulher em deficit`() {
        val profile = UserProfile(
            name = "Maria",
            birthDateIso = "1996-01-10",
            sex = Sex.FEMALE,
            heightCm = 155.0,
            targetWeightKg = 48.0
        )

        val result = NutritionMetricsCalculator.calculateNutritionEstimate(
            profile = profile,
            currentWeightKg = 52.0,
            activityLevel = ActivityLevel.SEDENTARY,
            today = today
        )

        assertNotNull(result)
        assertEquals(NutritionGoalMode.DEFICIT, result.goalMode)
        assertTrue(result.suggestedCaloriesKcal >= 1200)
    }

    @Test
    fun `calcula superavit quando meta esta acima do peso atual`() {
        val profile = UserProfile(
            name = "Alex",
            birthDateIso = "2000-06-01",
            sex = Sex.OTHER,
            heightCm = 172.0,
            targetWeightKg = 72.0
        )

        val result = NutritionMetricsCalculator.calculateNutritionEstimate(
            profile = profile,
            currentWeightKg = 64.0,
            activityLevel = ActivityLevel.ACTIVE,
            today = today
        )

        assertNotNull(result)
        assertEquals(NutritionGoalMode.SURPLUS, result.goalMode)
        assertEquals(result.tdeeKcal + 300, result.suggestedCaloriesKcal)
    }
}

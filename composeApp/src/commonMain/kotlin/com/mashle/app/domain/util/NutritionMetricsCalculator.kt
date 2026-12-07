package com.mashle.app.domain.util

import com.mashle.app.domain.model.ActivityLevel
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.UserProfile
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt
import kotlin.time.Clock

enum class NutritionGoalMode(val labelPtBr: String) {
    DEFICIT("Déficit moderado"),
    MAINTENANCE("Manutenção"),
    SURPLUS("Superávit leve")
}

data class NutritionEstimate(
    val ageYears: Int,
    val bmrKcal: Int,
    val tdeeKcal: Int,
    val suggestedCaloriesKcal: Int,
    val proteinGramsPerDay: Int,
    val goalMode: NutritionGoalMode,
    val activityLevel: ActivityLevel
)

/**
 * Calculadora local de gasto energético (Mifflin-St Jeor) e meta educativa de proteínas.
 *
 * 100% offline e informativa — não substitui acompanhamento nutricional ou médico.
 */
object NutritionMetricsCalculator {

    fun calculateAgeYears(
        birthDateIso: String,
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    ): Int? {
        val birthDate = runCatching { LocalDate.parse(birthDateIso.trim()) }.getOrNull() ?: return null
        if (birthDate > today) return null

        var age = today.year - birthDate.year
        val birthMonth = birthDate.month.ordinal + 1
        val todayMonth = today.month.ordinal + 1
        if (todayMonth < birthMonth || (todayMonth == birthMonth && today.day < birthDate.day)) {
            age--
        }
        return age.takeIf { it in 10..120 }
    }

    fun calculateNutritionEstimate(
        profile: UserProfile,
        currentWeightKg: Double,
        activityLevel: ActivityLevel,
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    ): NutritionEstimate? {
        if (!currentWeightKg.isFinite() || currentWeightKg !in 20.0..400.0) return null
        if (!profile.heightCm.isFinite() || profile.heightCm !in 80.0..260.0) return null

        val age = calculateAgeYears(profile.birthDateIso, today) ?: return null

        // Equação de Mifflin-St Jeor
        val base = (10.0 * currentWeightKg) + (6.25 * profile.heightCm) - (5.0 * age)
        val sexOffset = when (profile.sex) {
            Sex.MALE -> 5.0
            Sex.FEMALE -> -161.0
            Sex.OTHER -> -78.0 // Ponto médio educativo entre masculino e feminino
        }
        val bmr = (base + sexOffset).roundToInt().coerceIn(900, 4500)
        val tdee = (bmr * activityLevel.tdeeMultiplier).roundToInt().coerceIn(1100, 6500)

        val diffToTarget = profile.targetWeightKg - currentWeightKg
        val minSafeCalories = if (profile.sex == Sex.FEMALE) 1200 else 1400
        val (goalMode, suggestedCalories) = when {
            diffToTarget < -0.5 -> NutritionGoalMode.DEFICIT to (tdee - 400).coerceAtLeast(minSafeCalories)
            diffToTarget > 0.5 -> NutritionGoalMode.SURPLUS to (tdee + 300).coerceAtMost(6800)
            else -> NutritionGoalMode.MAINTENANCE to tdee
        }

        // Em déficit, usa o menor peso entre atual e meta (piso 45 kg) para evitar superestimar proteína
        val proteinReferenceKg = if (goalMode == NutritionGoalMode.DEFICIT) {
            minOf(currentWeightKg, profile.targetWeightKg.coerceAtLeast(45.0))
        } else {
            currentWeightKg
        }
        val rawProtein = (proteinReferenceKg * activityLevel.proteinGramsPerKg).coerceIn(50.0, 260.0)
        val roundedProtein = ((rawProtein / 5.0).roundToInt() * 5).coerceIn(50, 260)

        return NutritionEstimate(
            ageYears = age,
            bmrKcal = bmr,
            tdeeKcal = tdee,
            suggestedCaloriesKcal = suggestedCalories,
            proteinGramsPerDay = roundedProtein,
            goalMode = goalMode,
            activityLevel = activityLevel
        )
    }
}

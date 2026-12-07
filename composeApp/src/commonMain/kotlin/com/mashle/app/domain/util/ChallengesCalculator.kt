package com.mashle.app.domain.util

import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

data class ConsistencyChallenge(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    val current: Int,
    val target: Int
) {
    val progressFraction: Float
        get() = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    val isCompleted: Boolean
        get() = current >= target
}

/**
 * Calcula os Desafios de Constância do Mashle (focados em hábito e sem expor peso exato).
 */
object ChallengesCalculator {

    fun evaluateChallenges(
        weights: List<WeightEntry>,
        measurements: List<MeasurementEntry>,
        workoutDatesIso: Set<String>,
        hydrationGoalDatesIso: Set<String>,
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): List<ConsistencyChallenge> {
        val weightDates = weights.mapNotNull {
            runCatching { LocalDate.parse(DateTimeUtils.formatDateIso(it.recordedAtEpochMillis, timeZone)) }.getOrNull()
        }.toSet()

        val measurementDates = measurements.mapNotNull {
            runCatching { LocalDate.parse(DateTimeUtils.formatDateIso(it.recordedAtEpochMillis, timeZone)) }.getOrNull()
        }.toSet()

        val workoutDates = workoutDatesIso.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        val hydrationDates = hydrationGoalDatesIso.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()

        val allActiveDates = weightDates + measurementDates + workoutDates + hydrationDates

        // 1. Desafio 7 dias de foco (dias ativos nos últimos 7 dias)
        val cutoff7 = today.minus(DatePeriod(days = 6))
        val activeLast7 = allActiveDates.count { it in cutoff7..today }

        // 2. Desafio Hidratação (bater meta de água em 7 dias nos últimos 14 dias)
        val cutoff14 = today.minus(DatePeriod(days = 13))
        val hydrationLast14 = hydrationDates.count { it in cutoff14..today }

        // 3. Desafio 12 Treinos no mês (check-ins nos últimos 30 dias)
        val cutoff30 = today.minus(DatePeriod(days = 29))
        val workoutsLast30 = workoutDates.count { it in cutoff30..today }

        // 4. Desafio 4 Semanas de Medidas (semanas distintas com registro de medidas nos últimos 60 dias)
        val cutoff60 = today.minus(DatePeriod(days = 59))
        val distinctMeasurementWeeks = measurementDates
            .filter { it in cutoff60..today }
            .map { it.toEpochDays() / 7L }
            .toSet()
            .size

        return listOf(
            ConsistencyChallenge(
                id = "focus_7d",
                emoji = "🔥",
                title = "7 dias de foco",
                description = "Mantenha ao menos 1 hábito (peso, medida, treino ou água) nos últimos 7 dias",
                current = activeLast7.coerceAtMost(7),
                target = 7
            ),
            ConsistencyChallenge(
                id = "hydration_7d",
                emoji = "💧",
                title = "Hidratação em dia",
                description = "Bata sua meta diária de água em 7 dias nas últimas 2 semanas",
                current = hydrationLast14.coerceAtMost(7),
                target = 7
            ),
            ConsistencyChallenge(
                id = "workouts_12_month",
                emoji = "💪",
                title = "12 treinos no mês",
                description = "Marque \"Treinei hoje\" em 12 dias nos últimos 30 dias",
                current = workoutsLast30.coerceAtMost(12),
                target = 12
            ),
            ConsistencyChallenge(
                id = "measurements_4w",
                emoji = "📏",
                title = "4 semanas de medidas",
                description = "Registre medidas corporais em 4 semanas diferentes",
                current = distinctMeasurementWeeks.coerceAtMost(4),
                target = 4
            )
        )
    }
}

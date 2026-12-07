package com.mashle.app.domain.util

import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

data class HeatmapDayCell(
    val dateIso: String,
    val dayOfMonth: Int,
    /** 0 = inativo, 1 = 1 hábito, 2 = 2 hábitos, 3 = 3 ou mais hábitos no dia */
    val intensity: Int,
    val hasWeight: Boolean,
    val hasMeasurement: Boolean,
    val hasWorkout: Boolean,
    val hasHydrationGoal: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean
)

data class MonthlyHeatmapData(
    val year: Int,
    val monthNumber: Int,
    val monthLabelPtBr: String,
    /** Quantidade de células vazias antes do dia 1 (Domingo = 0 .. Sábado = 6). */
    val leadingEmptySlots: Int,
    val days: List<HeatmapDayCell>,
    val activeDaysInMonth: Int,
    val workoutsInMonth: Int,
    val currentHabitStreakDays: Int,
    val longestHabitStreakDays: Int,
    val canGoNextMonth: Boolean
)

/**
 * Gera o Mapa de Calor Mensal de Constância (estilo GitHub/Duolingo),
 * combinando registros de peso, medidas, treinos e meta diária de hidratação.
 */
object ConsistencyCalendarCalculator {

    private val MONTH_NAMES_PT_BR = listOf(
        "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
        "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
    )

    fun buildMonthlyHeatmap(
        weights: List<WeightEntry>,
        measurements: List<MeasurementEntry>,
        workoutDatesIso: Set<String>,
        hydrationGoalDatesIso: Set<String>,
        monthOffset: Int = 0,
        today: LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): MonthlyHeatmapData {
        val safeOffset = monthOffset.coerceAtMost(0)
        val firstOfCurrentMonth = LocalDate(today.year, today.month, 1)
        val targetFirstDay = firstOfCurrentMonth.plus(DatePeriod(months = safeOffset))
        val targetYear = targetFirstDay.year
        val targetMonthNumber = targetFirstDay.month.ordinal + 1

        val weightDates = weights.map { DateTimeUtils.formatDateIso(it.recordedAtEpochMillis, timeZone) }.toSet()
        val measurementDates = measurements.map { DateTimeUtils.formatDateIso(it.recordedAtEpochMillis, timeZone) }.toSet()

        val allActiveDates = (weightDates + measurementDates + workoutDatesIso + hydrationGoalDatesIso)
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .toSet()

        val (currentStreak, longestStreak) = calculateStreaks(allActiveDates, today)

        val nextMonthFirst = targetFirstDay.plus(DatePeriod(months = 1))
        val daysInMonth = (nextMonthFirst.toEpochDays() - targetFirstDay.toEpochDays()).toInt()
        val leadingEmptySlots = dayOfWeekToSundayZeroIndex(targetFirstDay.dayOfWeek)

        var activeInMonth = 0
        var workoutsInMonth = 0
        val cells = (1..daysInMonth).map { dayNum ->
            val date = LocalDate(targetYear, targetMonthNumber, dayNum)
            val iso = formatLocalDateIso(date)
            val hasWeight = iso in weightDates
            val hasMeasurement = iso in measurementDates
            val hasWorkout = iso in workoutDatesIso
            val hasHydration = iso in hydrationGoalDatesIso

            val count = listOf(hasWeight, hasMeasurement, hasWorkout, hasHydration).count { it }
            val intensity = count.coerceIn(0, 3)
            if (intensity > 0) activeInMonth++
            if (hasWorkout) workoutsInMonth++

            HeatmapDayCell(
                dateIso = iso,
                dayOfMonth = dayNum,
                intensity = intensity,
                hasWeight = hasWeight,
                hasMeasurement = hasMeasurement,
                hasWorkout = hasWorkout,
                hasHydrationGoal = hasHydration,
                isToday = date == today,
                isFuture = date > today
            )
        }

        val monthLabel = "${MONTH_NAMES_PT_BR[(targetMonthNumber - 1).coerceIn(0, 11)]} $targetYear"
        return MonthlyHeatmapData(
            year = targetYear,
            monthNumber = targetMonthNumber,
            monthLabelPtBr = monthLabel,
            leadingEmptySlots = leadingEmptySlots,
            days = cells,
            activeDaysInMonth = activeInMonth,
            workoutsInMonth = workoutsInMonth,
            currentHabitStreakDays = currentStreak,
            longestHabitStreakDays = longestStreak,
            canGoNextMonth = safeOffset < 0
        )
    }

    private fun calculateStreaks(activeDates: Set<LocalDate>, today: LocalDate): Pair<Int, Int> {
        if (activeDates.isEmpty()) return 0 to 0

        // Sequência atual: considera hoje ou ontem como âncora para não punir antes do registro do dia
        var current = 0
        val startAnchor = when {
            today in activeDates -> today
            today.minus(DatePeriod(days = 1)) in activeDates -> today.minus(DatePeriod(days = 1))
            else -> null
        }
        if (startAnchor != null) {
            var cursor: LocalDate = startAnchor
            while (cursor in activeDates) {
                current++
                cursor = cursor.minus(DatePeriod(days = 1))
            }
        }

        // Maior sequência histórica
        val sorted = activeDates.sorted()
        var longest = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i].toEpochDays() - sorted[i - 1].toEpochDays() == 1L) {
                run++
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }

        return current to longest
    }

    private fun dayOfWeekToSundayZeroIndex(dayOfWeek: DayOfWeek): Int = when (dayOfWeek) {
        DayOfWeek.SUNDAY -> 0
        DayOfWeek.MONDAY -> 1
        DayOfWeek.TUESDAY -> 2
        DayOfWeek.WEDNESDAY -> 3
        DayOfWeek.THURSDAY -> 4
        DayOfWeek.FRIDAY -> 5
        DayOfWeek.SATURDAY -> 6
    }

    private fun formatLocalDateIso(date: LocalDate): String {
        val y = date.year.toString().padStart(4, '0')
        val m = (date.month.ordinal + 1).toString().padStart(2, '0')
        val d = date.day.toString().padStart(2, '0')
        return "$y-$m-$d"
    }
}

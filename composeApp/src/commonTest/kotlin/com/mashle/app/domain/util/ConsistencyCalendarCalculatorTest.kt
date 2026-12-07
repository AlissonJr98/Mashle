package com.mashle.app.domain.util

import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConsistencyCalendarCalculatorTest {

    private val tz = TimeZone.UTC
    private val today = LocalDate(2026, 12, 7)

    private fun epochAt(date: LocalDate): Long =
        LocalDateTime(date, LocalTime(12, 0)).toInstant(tz).toEpochMilliseconds()

    @Test
    fun `calcula intensidade por quantidade de habitos e sequencia`() {
        val weights = listOf(
            WeightEntry(1, 80.0, epochAt(LocalDate(2026, 12, 5)), null),
            WeightEntry(2, 79.8, epochAt(LocalDate(2026, 12, 6)), null),
            WeightEntry(3, 79.6, epochAt(LocalDate(2026, 12, 7)), null)
        )
        val measurements = listOf(
            MeasurementEntry(
                id = 1,
                waistCm = 85.0,
                hipCm = null,
                chestCm = null,
                armCm = null,
                thighCm = null,
                neckCm = null,
                recordedAtEpochMillis = epochAt(LocalDate(2026, 12, 7))
            )
        )
        val workouts = setOf("2026-12-06", "2026-12-07")
        val hydration = setOf("2026-12-07")

        val heatmap = ConsistencyCalendarCalculator.buildMonthlyHeatmap(
            weights = weights,
            measurements = measurements,
            workoutDatesIso = workouts,
            hydrationGoalDatesIso = hydration,
            monthOffset = 0,
            today = today,
            timeZone = tz
        )

        assertEquals("Dezembro 2026", heatmap.monthLabelPtBr)
        assertEquals(31, heatmap.days.size)
        assertEquals(3, heatmap.activeDaysInMonth)
        assertEquals(2, heatmap.workoutsInMonth)
        assertEquals(3, heatmap.currentHabitStreakDays)
        assertEquals(3, heatmap.longestHabitStreakDays)
        assertFalse(heatmap.canGoNextMonth)

        val day5 = heatmap.days.first { it.dayOfMonth == 5 }
        val day6 = heatmap.days.first { it.dayOfMonth == 6 }
        val day7 = heatmap.days.first { it.dayOfMonth == 7 }

        assertEquals(1, day5.intensity)
        assertEquals(2, day6.intensity)
        assertEquals(3, day7.intensity)
        assertTrue(day7.isToday)
    }

    @Test
    fun `permite navegar para mes anterior`() {
        val heatmap = ConsistencyCalendarCalculator.buildMonthlyHeatmap(
            weights = emptyList(),
            measurements = emptyList(),
            workoutDatesIso = emptySet(),
            hydrationGoalDatesIso = emptySet(),
            monthOffset = -1,
            today = today,
            timeZone = tz
        )

        assertEquals("Novembro 2026", heatmap.monthLabelPtBr)
        assertEquals(30, heatmap.days.size)
        assertTrue(heatmap.canGoNextMonth)
    }
}

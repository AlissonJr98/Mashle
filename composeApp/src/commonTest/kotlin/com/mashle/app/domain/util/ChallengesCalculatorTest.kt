package com.mashle.app.domain.util

import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChallengesCalculatorTest {

    private val tz = TimeZone.UTC
    private val today = LocalDate(2026, 12, 7)

    private fun epochAt(date: LocalDate): Long =
        LocalDateTime(date, LocalTime(12, 0)).toInstant(tz).toEpochMilliseconds()

    private fun iso(date: LocalDate): String =
        "${date.year}-${(date.month.ordinal + 1).toString().padStart(2, '0')}-${date.day.toString().padStart(2, '0')}"

    @Test
    fun `conclui desafios de foco hidratacao treinos e medidas`() {
        val last7Weights = (0..6).map { offset ->
            WeightEntry(offset.toLong() + 1, 78.0, epochAt(today.minus(DatePeriod(days = offset))), null)
        }
        val hydration7 = (0..6).map { iso(today.minus(DatePeriod(days = it))) }.toSet()
        val workouts12 = (0..11).map { iso(today.minus(DatePeriod(days = it * 2))) }.toSet()
        val measurements4Weeks = listOf(0, 7, 14, 21).mapIndexed { idx, daysAgo ->
            MeasurementEntry(
                id = idx.toLong() + 1,
                waistCm = 84.0,
                hipCm = null,
                chestCm = null,
                armCm = null,
                thighCm = null,
                neckCm = null,
                recordedAtEpochMillis = epochAt(today.minus(DatePeriod(days = daysAgo)))
            )
        }

        val challenges = ChallengesCalculator.evaluateChallenges(
            weights = last7Weights,
            measurements = measurements4Weeks,
            workoutDatesIso = workouts12,
            hydrationGoalDatesIso = hydration7,
            today = today,
            timeZone = tz
        )

        assertEquals(4, challenges.size)
        assertTrue(challenges.all { it.isCompleted })
        assertTrue(challenges.all { it.progressFraction == 1f })
    }
}

package com.mashle.app.domain.util

import com.mashle.app.domain.model.AchievementId
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.UserProfile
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

class AchievementEngineTest {

    private val utc = TimeZone.UTC
    private val profile = UserProfile(
        name = "Alisson",
        birthDateIso = "1998-05-15",
        sex = Sex.MALE,
        heightCm = 175.0,
        targetWeightKg = 70.0
    )

    private fun epochAt(year: Int, month: Int, day: Int): Long =
        LocalDateTime(LocalDate(year, month, day), LocalTime(8, 0))
            .toInstant(utc)
            .toEpochMilliseconds()

    @Test
    fun semRegistrosTodasConquistasFicamBloqueadas() {
        val summary = AchievementEngine.evaluate(
            profile = profile,
            weights = emptyList(),
            measurements = emptyList(),
            timeZone = utc,
            today = LocalDate(2026, 12, 2)
        )

        assertEquals(0, summary.unlockedCount)
        assertEquals(0, summary.currentStreakDays)
        assertEquals(0, summary.longestStreakDays)
    }

    @Test
    fun desbloqueiaSequenciaDeDiasEMarcosDeMetaEMedidas() {
        val weights = listOf(
            WeightEntry(id = 1, weightKg = 80.0, recordedAtEpochMillis = epochAt(2026, 11, 28)),
            WeightEntry(id = 2, weightKg = 78.0, recordedAtEpochMillis = epochAt(2026, 11, 29)),
            WeightEntry(id = 3, weightKg = 76.0, recordedAtEpochMillis = epochAt(2026, 11, 30)),
            WeightEntry(id = 4, weightKg = 75.0, recordedAtEpochMillis = epochAt(2026, 12, 1)),
            WeightEntry(id = 5, weightKg = 74.0, recordedAtEpochMillis = epochAt(2026, 12, 2))
        )
        val measurements = listOf(
            MeasurementEntry(id = 1, recordedAtEpochMillis = epochAt(2026, 12, 2), waistCm = 82.0)
        )

        val summary = AchievementEngine.evaluate(
            profile = profile,
            weights = weights,
            measurements = measurements,
            timeZone = utc,
            today = LocalDate(2026, 12, 2)
        )

        assertEquals(5, summary.currentStreakDays)
        assertEquals(5, summary.longestStreakDays)
        assertEquals(60, summary.goalProgressPercent)

        val unlocked = summary.items.filter { it.unlocked }.map { it.id }.toSet()
        assertTrue(AchievementId.FIRST_WEIGHT in unlocked)
        assertTrue(AchievementId.WEIGHTS_5 in unlocked)
        assertTrue(AchievementId.STREAK_3 in unlocked)
        assertTrue(AchievementId.FIRST_MEASUREMENT in unlocked)
        assertTrue(AchievementId.GOAL_25 in unlocked)
        assertTrue(AchievementId.GOAL_50 in unlocked)

        assertFalse(AchievementId.STREAK_7 in unlocked)
        assertFalse(AchievementId.GOAL_75 in unlocked)
        assertFalse(AchievementId.GOAL_100 in unlocked)
    }
}

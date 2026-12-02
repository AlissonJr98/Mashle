package com.mashle.app.domain.util

import com.mashle.app.domain.model.AchievementId
import com.mashle.app.domain.model.AchievementStatus
import com.mashle.app.domain.model.AchievementSummary
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Motor puro de cálculo de conquistas (badges) e sequência de dias (streak).
 * 100% multiplataforma e testável sem depender de Android ou Firebase.
 */
object AchievementEngine {

    fun evaluate(
        profile: UserProfile?,
        weights: List<WeightEntry>,
        measurements: List<MeasurementEntry>,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        today: LocalDate? = null
    ): AchievementSummary {
        val sortedWeightsAsc = weights.sortedBy { it.recordedAtEpochMillis }
        val oldestWeight = sortedWeightsAsc.firstOrNull()
        val latestWeight = sortedWeightsAsc.lastOrNull()

        val goalProgress = if (profile != null && oldestWeight != null && latestWeight != null) {
            HealthMetricsCalculator.calculateGoalProgress(
                startWeightKg = oldestWeight.weightKg,
                currentWeightKg = latestWeight.weightKg,
                targetWeightKg = profile.targetWeightKg
            )
        } else {
            null
        }

        val progressPercent = goalProgress?.let { (it.progressFraction * 100f).toInt().coerceIn(0, 100) }
        val totalDeltaKg = if (oldestWeight != null && latestWeight != null && sortedWeightsAsc.size >= 2) {
            latestWeight.weightKg - oldestWeight.weightKg
        } else {
            null
        }

        val uniqueDatesDesc = sortedWeightsAsc
            .map { Instant.fromEpochMilliseconds(it.recordedAtEpochMillis).toLocalDateTime(timeZone).date }
            .distinct()
            .sortedDescending()

        val referenceDay = today ?: Instant.fromEpochMilliseconds(DateTimeUtils.nowEpochMillis())
            .toLocalDateTime(timeZone).date

        val currentStreak = calculateCurrentStreak(uniqueDatesDesc, referenceDay)
        val longestStreak = calculateLongestStreak(uniqueDatesDesc)

        val unlockedSet = buildSet {
            if (sortedWeightsAsc.isNotEmpty()) add(AchievementId.FIRST_WEIGHT)
            if (sortedWeightsAsc.size >= 5) add(AchievementId.WEIGHTS_5)
            if (sortedWeightsAsc.size >= 15) add(AchievementId.WEIGHTS_15)

            if (longestStreak >= 3) add(AchievementId.STREAK_3)
            if (longestStreak >= 7) add(AchievementId.STREAK_7)
            if (longestStreak >= 30) add(AchievementId.STREAK_30)

            if (measurements.isNotEmpty()) add(AchievementId.FIRST_MEASUREMENT)
            if (measurements.size >= 5) add(AchievementId.MEASUREMENTS_5)

            if (progressPercent != null) {
                if (progressPercent >= 25) add(AchievementId.GOAL_25)
                if (progressPercent >= 50) add(AchievementId.GOAL_50)
                if (progressPercent >= 75) add(AchievementId.GOAL_75)
                if (goalProgress.isGoalReached) add(AchievementId.GOAL_100)
            }
        }

        val items = AchievementId.entries.map { id ->
            AchievementStatus(id = id, unlocked = id in unlockedSet)
        }

        return AchievementSummary(
            items = items,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            goalProgressPercent = progressPercent,
            totalWeightDeltaKg = totalDeltaKg,
            latestWeightKg = latestWeight?.weightKg
        )
    }

    private fun calculateCurrentStreak(uniqueDatesDesc: List<LocalDate>, today: LocalDate): Int {
        if (uniqueDatesDesc.isEmpty()) return 0
        val yesterday = today.minus(DatePeriod(days = 1))
        val first = uniqueDatesDesc.first()
        // Sequência continua ativa se o usuário registrou hoje ou ontem
        if (first != today && first != yesterday) return 0

        var streak = 1
        var expected = first.minus(DatePeriod(days = 1))
        for (i in 1 until uniqueDatesDesc.size) {
            if (uniqueDatesDesc[i] == expected) {
                streak += 1
                expected = expected.minus(DatePeriod(days = 1))
            } else {
                break
            }
        }
        return streak
    }

    private fun calculateLongestStreak(uniqueDatesDesc: List<LocalDate>): Int {
        if (uniqueDatesDesc.isEmpty()) return 0
        var best = 1
        var current = 1
        for (i in 1 until uniqueDatesDesc.size) {
            val prevDate = uniqueDatesDesc[i - 1]
            val currDate = uniqueDatesDesc[i]
            if (currDate == prevDate.minus(DatePeriod(days = 1))) {
                current += 1
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }
}

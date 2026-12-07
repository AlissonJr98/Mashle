package com.mashle.app.domain.util

import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import kotlin.test.Test
import kotlin.test.assertTrue

class SmartInsightsCalculatorTest {

    private val dayMs = 24L * 60L * 60L * 1000L
    private val now = 1_800_000_000_000L

    @Test
    fun `detecta recomposicao corporal quando peso estabiliza e cintura reduz`() {
        val weights = listOf(
            WeightEntry(4, 80.1, now - 1 * dayMs, null),
            WeightEntry(3, 80.0, now - 6 * dayMs, null),
            WeightEntry(2, 80.2, now - 12 * dayMs, null),
            WeightEntry(1, 80.0, now - 18 * dayMs, null)
        )
        val measurements = listOf(
            MeasurementEntry(2, waistCm = 84.0, hipCm = null, chestCm = null, armCm = null, thighCm = null, neckCm = null, recordedAtEpochMillis = now - 2 * dayMs),
            MeasurementEntry(1, waistCm = 86.2, hipCm = null, chestCm = null, armCm = null, thighCm = null, neckCm = null, recordedAtEpochMillis = now - 25 * dayMs)
        )

        val insights = SmartInsightsCalculator.buildInsights(
            weightsDesc = weights,
            measurementsDesc = measurements,
            weightUnit = WeightUnit.KG,
            lengthUnit = LengthUnit.CM,
            nowEpochMillis = now
        )

        assertTrue(insights.any { it.id == "recomp_detected" && it.tone == SmartInsightTone.POSITIVE })
    }

    @Test
    fun `detecta plato puro quando peso estabiliza sem reducao de cintura`() {
        val weights = listOf(
            WeightEntry(4, 78.2, now - 1 * dayMs, null),
            WeightEntry(3, 78.1, now - 6 * dayMs, null),
            WeightEntry(2, 78.3, now - 11 * dayMs, null),
            WeightEntry(1, 78.1, now - 16 * dayMs, null)
        )

        val insights = SmartInsightsCalculator.buildInsights(
            weightsDesc = weights,
            measurementsDesc = emptyList(),
            weightUnit = WeightUnit.KG,
            lengthUnit = LengthUnit.CM,
            nowEpochMillis = now
        )

        assertTrue(insights.any { it.id == "plateau_detected" && it.tone == SmartInsightTone.ATTENTION })
    }

    @Test
    fun `detecta variacao significativa entre tags de jejum e noite`() {
        val weights = listOf(
            WeightEntry(4, 79.0, now - 1 * dayMs, "[Em jejum]"),
            WeightEntry(3, 80.1, now - 2 * dayMs, "[Noite]"),
            WeightEntry(2, 79.1, now - 4 * dayMs, "[Em jejum]"),
            WeightEntry(1, 80.2, now - 5 * dayMs, "[Após refeição]")
        )

        val insights = SmartInsightsCalculator.buildInsights(
            weightsDesc = weights,
            measurementsDesc = emptyList(),
            weightUnit = WeightUnit.KG,
            lengthUnit = LengthUnit.CM,
            nowEpochMillis = now
        )

        assertTrue(insights.any { it.id == "tag_timing_variance" })
    }
}

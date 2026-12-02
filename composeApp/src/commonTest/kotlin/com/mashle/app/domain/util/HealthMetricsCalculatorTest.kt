package com.mashle.app.domain.util

import com.mashle.app.domain.model.WeightEntry
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HealthMetricsCalculatorTest {

    @Test
    fun calculaImcEClassificacaoCorretamente() {
        // 70 kg / (1.75 m)^2 = 22.857... -> Peso normal
        val normal = HealthMetricsCalculator.calculateBmi(weightKg = 70.0, heightCm = 175.0)
        assertNotNull(normal)
        assertTrue(abs(normal.value - 22.857) < 0.01)
        assertEquals(BmiCategory.NORMAL, normal.category)

        assertEquals(BmiCategory.UNDERWEIGHT, HealthMetricsCalculator.calculateBmi(50.0, 175.0)?.category)
        assertEquals(BmiCategory.OVERWEIGHT, HealthMetricsCalculator.calculateBmi(82.0, 175.0)?.category)
        assertEquals(BmiCategory.OBESE_1, HealthMetricsCalculator.calculateBmi(98.0, 175.0)?.category)
        assertEquals(BmiCategory.OBESE_2, HealthMetricsCalculator.calculateBmi(112.0, 175.0)?.category)
        assertEquals(BmiCategory.OBESE_3, HealthMetricsCalculator.calculateBmi(130.0, 175.0)?.category)
    }

    @Test
    fun validaFronteirasExatasDeImcEEntradasInvalidas() {
        // Para altura de 100 cm (1 m), o IMC é numericamente igual ao peso em kg
        assertEquals(BmiCategory.UNDERWEIGHT, HealthMetricsCalculator.calculateBmi(18.49, 100.0)?.category)
        assertEquals(BmiCategory.NORMAL, HealthMetricsCalculator.calculateBmi(18.5, 100.0)?.category)
        assertEquals(BmiCategory.OVERWEIGHT, HealthMetricsCalculator.calculateBmi(25.0, 100.0)?.category)
        assertEquals(BmiCategory.OBESE_1, HealthMetricsCalculator.calculateBmi(30.0, 100.0)?.category)
        assertEquals(BmiCategory.OBESE_2, HealthMetricsCalculator.calculateBmi(35.0, 100.0)?.category)
        assertEquals(BmiCategory.OBESE_3, HealthMetricsCalculator.calculateBmi(40.0, 100.0)?.category)

        // Entradas inválidas, NaN ou infinito nunca travam o aplicativo
        assertNull(HealthMetricsCalculator.calculateBmi(0.0, 175.0))
        assertNull(HealthMetricsCalculator.calculateBmi(70.0, 0.0))
        assertNull(HealthMetricsCalculator.calculateBmi(-10.0, 175.0))
        assertNull(HealthMetricsCalculator.calculateBmi(Double.NaN, 175.0))
        assertNull(HealthMetricsCalculator.calculateBmi(70.0, Double.POSITIVE_INFINITY))
    }

    @Test
    fun calculaProgressoParaPerderPeso() {
        val mid = HealthMetricsCalculator.calculateGoalProgress(
            startWeightKg = 80.0,
            currentWeightKg = 75.0,
            targetWeightKg = 70.0
        )
        assertTrue(abs(mid.progressFraction - 0.5f) < 0.001f)
        assertTrue(abs(mid.remainingKg - 5.0) < 0.001)
        assertFalse(mid.isGoalReached)
        assertTrue(mid.isLosingGoal)

        // Meta atingida ou ultrapassada
        val reached = HealthMetricsCalculator.calculateGoalProgress(
            startWeightKg = 80.0,
            currentWeightKg = 69.5,
            targetWeightKg = 70.0
        )
        assertEquals(1f, reached.progressFraction)
        assertEquals(0.0, reached.remainingKg)
        assertTrue(reached.isGoalReached)

        // Foi na direção oposta -> progresso trava em 0% (não fica negativo)
        val regressed = HealthMetricsCalculator.calculateGoalProgress(
            startWeightKg = 80.0,
            currentWeightKg = 82.0,
            targetWeightKg = 70.0
        )
        assertEquals(0f, regressed.progressFraction)
        assertTrue(abs(regressed.remainingKg - 12.0) < 0.001)
        assertFalse(regressed.isGoalReached)
    }

    @Test
    fun calculaProgressoParaGanharPesoEMetaIgualAoInicio() {
        val gaining = HealthMetricsCalculator.calculateGoalProgress(
            startWeightKg = 60.0,
            currentWeightKg = 67.5,
            targetWeightKg = 70.0
        )
        assertTrue(abs(gaining.progressFraction - 0.75f) < 0.001f)
        assertTrue(abs(gaining.remainingKg - 2.5) < 0.001)
        assertFalse(gaining.isGoalReached)
        assertFalse(gaining.isLosingGoal)

        // Quando o peso inicial já está na meta
        val alreadyAtGoal = HealthMetricsCalculator.calculateGoalProgress(
            startWeightKg = 70.0,
            currentWeightKg = 70.0,
            targetWeightKg = 70.0
        )
        assertEquals(1f, alreadyAtGoal.progressFraction)
        assertEquals(0.0, alreadyAtGoal.remainingKg)
        assertTrue(alreadyAtGoal.isGoalReached)
    }

    @Test
    fun filtraRegistrosDoGraficoPorPeriodoEOrdenaCrescente() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 200L * dayMs

        val entries = listOf(
            WeightEntry(id = 1, weightKg = 75.0, recordedAtEpochMillis = now - 2 * dayMs),
            WeightEntry(id = 2, weightKg = 76.0, recordedAtEpochMillis = now - 15 * dayMs),
            WeightEntry(id = 3, weightKg = 78.0, recordedAtEpochMillis = now - 60 * dayMs),
            WeightEntry(id = 4, weightKg = 82.0, recordedAtEpochMillis = now - 140 * dayMs)
        )

        val d7 = HealthMetricsCalculator.filterWeightsForChart(entries, ChartPeriod.DAYS_7, now)
        assertEquals(listOf(1L), d7.map { it.id })

        val d30 = HealthMetricsCalculator.filterWeightsForChart(entries, ChartPeriod.DAYS_30, now)
        assertEquals(listOf(2L, 1L), d30.map { it.id })

        val m3 = HealthMetricsCalculator.filterWeightsForChart(entries, ChartPeriod.MONTHS_3, now)
        assertEquals(listOf(3L, 2L, 1L), m3.map { it.id })

        val all = HealthMetricsCalculator.filterWeightsForChart(entries, ChartPeriod.ALL, now)
        assertEquals(listOf(4L, 3L, 2L, 1L), all.map { it.id })
    }
}

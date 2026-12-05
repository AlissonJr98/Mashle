package com.mashle.app.domain.util

import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.UserProfile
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
        assertEquals(BmiCategory.UNDERWEIGHT, HealthMetricsCalculator.calculateBmi(18.49, 100.0)?.category)
        assertEquals(BmiCategory.NORMAL, HealthMetricsCalculator.calculateBmi(18.5, 100.0)?.category)
        assertEquals(BmiCategory.OVERWEIGHT, HealthMetricsCalculator.calculateBmi(25.0, 100.0)?.category)
        assertEquals(BmiCategory.OBESE_1, HealthMetricsCalculator.calculateBmi(30.0, 100.0)?.category)
        assertEquals(BmiCategory.OBESE_2, HealthMetricsCalculator.calculateBmi(35.0, 100.0)?.category)
        assertEquals(BmiCategory.OBESE_3, HealthMetricsCalculator.calculateBmi(40.0, 100.0)?.category)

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

        val reached = HealthMetricsCalculator.calculateGoalProgress(
            startWeightKg = 80.0,
            currentWeightKg = 69.5,
            targetWeightKg = 70.0
        )
        assertEquals(1f, reached.progressFraction)
        assertEquals(0.0, reached.remainingKg)
        assertTrue(reached.isGoalReached)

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

    @Test
    fun calculaMediaMovelDe7DiasCorretamente() {
        val dayMs = 24L * 60L * 60L * 1000L
        val base = 100L * dayMs

        val entries = listOf(
            WeightEntry(id = 1, weightKg = 80.0, recordedAtEpochMillis = base),
            WeightEntry(id = 2, weightKg = 78.0, recordedAtEpochMillis = base + 2 * dayMs),
            WeightEntry(id = 3, weightKg = 76.0, recordedAtEpochMillis = base + 6 * dayMs),
            // 10 dias depois do id=1: janela de 7 dias inclui apenas id=3 (dia 6) e id=4 (dia 10)
            WeightEntry(id = 4, weightKg = 74.0, recordedAtEpochMillis = base + 10 * dayMs)
        )

        val trend = HealthMetricsCalculator.calculateMovingAverageTrend(entries, windowDays = 7)
        assertEquals(80.0, trend[1L]!!, 0.001)
        assertEquals(79.0, trend[2L]!!, 0.001) // (80 + 78) / 2
        assertEquals(78.0, trend[3L]!!, 0.001) // (80 + 78 + 76) / 3
        assertEquals(75.0, trend[4L]!!, 0.001) // (76 + 74) / 2
    }

    @Test
    fun montaSerieDeMedidasPorTipoEPeriodo() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 200L * dayMs

        val entries = listOf(
            MeasurementEntry(id = 3, recordedAtEpochMillis = now - 1 * dayMs, waistCm = 80.0, armCm = 35.0),
            MeasurementEntry(id = 2, recordedAtEpochMillis = now - 10 * dayMs, waistCm = 82.0, armCm = null),
            MeasurementEntry(id = 1, recordedAtEpochMillis = now - 50 * dayMs, waistCm = 85.0, armCm = 34.0)
        )

        val waist30d = HealthMetricsCalculator.buildMeasurementChartPoints(
            allMeasurements = entries,
            type = BodyMeasurementType.WAIST,
            period = ChartPeriod.DAYS_30,
            nowEpochMillis = now
        )
        assertEquals(listOf(2L, 3L), waist30d.map { it.id })
        assertEquals(listOf(82.0, 80.0), waist30d.map { it.value })

        val armAll = HealthMetricsCalculator.buildMeasurementChartPoints(
            allMeasurements = entries,
            type = BodyMeasurementType.ARM,
            period = ChartPeriod.ALL,
            nowEpochMillis = now
        )
        assertEquals(listOf(1L, 3L), armAll.map { it.id })
        assertEquals(listOf(34.0, 35.0), armAll.map { it.value })
    }

    @Test
    fun calculaPercentualGorduraUsNavyMasculinoEFeminino() {
        // Masculino: altura 178 cm, cintura 84 cm, pescoço 38 cm (~15.2% -> Fitness)
        val male = HealthMetricsCalculator.calculateUsNavyBodyFat(
            sex = Sex.MALE,
            heightCm = 178.0,
            waistCm = 84.0,
            neckCm = 38.0,
            hipCm = null,
            latestWeightKg = 78.0
        )
        assertNotNull(male)
        assertTrue(male.percentage in 13.0..18.0)
        assertEquals(BodyFatCategory.FITNESS, male.category)
        assertNotNull(male.leanMassKg)
        assertNotNull(male.fatMassKg)
        assertTrue(abs((male.leanMassKg + male.fatMassKg) - 78.0) < 0.01)

        // Feminino: altura 165 cm, cintura 70 cm, quadril 96 cm, pescoço 32 cm (~22% -> Fitness)
        val female = HealthMetricsCalculator.calculateUsNavyBodyFat(
            sex = Sex.FEMALE,
            heightCm = 165.0,
            waistCm = 70.0,
            neckCm = 32.0,
            hipCm = 96.0,
            latestWeightKg = 60.0
        )
        assertNotNull(female)
        assertTrue(female.percentage in 18.0..27.0)
        assertTrue(female.usedHipMeasurement)

        // Sem pescoço ou cintura <= pescoço -> null seguro
        assertNull(HealthMetricsCalculator.calculateUsNavyBodyFat(Sex.MALE, 178.0, 84.0, null, null))
        assertNull(HealthMetricsCalculator.calculateUsNavyBodyFat(Sex.MALE, 178.0, 35.0, 38.0, null))
        assertNull(HealthMetricsCalculator.calculateUsNavyBodyFat(Sex.FEMALE, 165.0, 70.0, 32.0, null))
    }

    @Test
    fun calculaRelacaoCinturaAlturaEResumoMensal() {
        val healthy = HealthMetricsCalculator.calculateWaistToHeightRatio(80.0, 175.0)
        assertNotNull(healthy)
        assertEquals(WaistHeightCategory.HEALTHY, healthy.category)

        val attention = HealthMetricsCalculator.calculateWaistToHeightRatio(92.0, 175.0)
        assertEquals(WaistHeightCategory.ATTENTION, attention?.category)

        val dayMs = 24L * 60L * 60L * 1000L
        val now = 200L * dayMs
        val weights = listOf(
            WeightEntry(id = 1, weightKg = 74.0, recordedAtEpochMillis = now - 2 * dayMs),
            WeightEntry(id = 2, weightKg = 76.0, recordedAtEpochMillis = now - 20 * dayMs),
            WeightEntry(id = 3, weightKg = 80.0, recordedAtEpochMillis = now - 45 * dayMs)
        )
        val measurements = listOf(
            MeasurementEntry(id = 1, recordedAtEpochMillis = now - 2 * dayMs, waistCm = 80.0),
            MeasurementEntry(id = 2, recordedAtEpochMillis = now - 25 * dayMs, waistCm = 83.0)
        )

        val summary = HealthMetricsCalculator.calculateMonthlySummary(weights, measurements, now)
        assertEquals(2, summary.weightCount)
        assertEquals(75.0, summary.averageWeightKg!!, 0.001)
        assertEquals(74.0, summary.minWeightKg!!, 0.001)
        assertEquals(76.0, summary.maxWeightKg!!, 0.001)
        assertEquals(-2.0, summary.weightChangeKg!!, 0.001)
        assertEquals(80.0, summary.previous30dAverageKg!!, 0.001)
        assertEquals(-3.0, summary.waistChangeCm!!, 0.001)
        assertEquals(3, summary.activeDaysCount)
    }

    @Test
    fun calculaProjecaoDeMetaERitmoSemanal() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 200L * dayMs

        // Perda saudável: -0.5 kg por semana (80 -> 79 em 14 dias), meta 75 kg -> faltam 4 kg = ~56 dias
        val healthyEntries = listOf(
            WeightEntry(id = 1, weightKg = 80.0, recordedAtEpochMillis = now - 14 * dayMs),
            WeightEntry(id = 2, weightKg = 79.5, recordedAtEpochMillis = now - 7 * dayMs),
            WeightEntry(id = 3, weightKg = 79.0, recordedAtEpochMillis = now)
        )
        val onTrack = HealthMetricsCalculator.calculateGoalProjection(healthyEntries, targetWeightKg = 75.0, nowEpochMillis = now)
        assertEquals(GoalPaceStatus.ON_TRACK, onTrack.paceStatus)
        assertNotNull(onTrack.weeklyRateKg)
        assertTrue(abs(onTrack.weeklyRateKg - (-0.5)) < 0.05)
        assertNotNull(onTrack.estimatedDaysToGoal)
        assertTrue(onTrack.estimatedDaysToGoal in 54..58)

        // Platô (peso estável)
        val flatEntries = listOf(
            WeightEntry(id = 1, weightKg = 79.0, recordedAtEpochMillis = now - 14 * dayMs),
            WeightEntry(id = 2, weightKg = 79.0, recordedAtEpochMillis = now)
        )
        assertEquals(
            GoalPaceStatus.PLATEAU,
            HealthMetricsCalculator.calculateGoalProjection(flatEntries, targetWeightKg = 75.0, nowEpochMillis = now).paceStatus
        )

        // Direção oposta
        val awayEntries = listOf(
            WeightEntry(id = 1, weightKg = 79.0, recordedAtEpochMillis = now - 7 * dayMs),
            WeightEntry(id = 2, weightKg = 80.0, recordedAtEpochMillis = now)
        )
        assertEquals(
            GoalPaceStatus.AWAY_FROM_GOAL,
            HealthMetricsCalculator.calculateGoalProjection(awayEntries, targetWeightKg = 75.0, nowEpochMillis = now).paceStatus
        )

        // Ritmo acelerado (> 1.1 kg/sem)
        val fastEntries = listOf(
            WeightEntry(id = 1, weightKg = 82.0, recordedAtEpochMillis = now - 7 * dayMs),
            WeightEntry(id = 2, weightKg = 80.0, recordedAtEpochMillis = now)
        )
        assertEquals(
            GoalPaceStatus.TOO_FAST,
            HealthMetricsCalculator.calculateGoalProjection(fastEntries, targetWeightKg = 75.0, nowEpochMillis = now).paceStatus
        )
    }

    @Test
    fun calculaComparativoDia1VsAgora() {
        val dayMs = 24L * 60L * 60L * 1000L
        val start = 100L * dayMs
        val now = 130L * dayMs
        val profile = UserProfile(
            name = "Alisson",
            birthDateIso = "1998-05-15",
            sex = Sex.MALE,
            heightCm = 175.0,
            targetWeightKg = 72.0
        )
        val weights = listOf(
            WeightEntry(id = 2, weightKg = 76.0, recordedAtEpochMillis = now),
            WeightEntry(id = 1, weightKg = 80.0, recordedAtEpochMillis = start)
        )
        val measurements = listOf(
            MeasurementEntry(id = 2, recordedAtEpochMillis = now, waistCm = 82.0, armCm = 36.0),
            MeasurementEntry(id = 1, recordedAtEpochMillis = start, waistCm = 86.0, armCm = 35.0)
        )

        val comparison = HealthMetricsCalculator.calculateBeforeAfterComparison(profile, weights, measurements)
        assertNotNull(comparison)
        assertEquals(30, comparison.daysElapsed)
        assertEquals(-4.0, comparison.weightDeltaKg!!, 0.001)
        assertEquals(2, comparison.measurementDeltas.size)
        val waistDelta = comparison.measurementDeltas.first { it.type == BodyMeasurementType.WAIST }
        assertEquals(-4.0, waistDelta.deltaCm, 0.001)
    }
}

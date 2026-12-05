package com.mashle.app.domain.util

import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt

/**
 * Classificações oficiais de IMC (Organização Mundial da Saúde).
 */
enum class BmiCategory(val labelPtBr: String) {
    UNDERWEIGHT("Abaixo do peso"),
    NORMAL("Peso normal"),
    OVERWEIGHT("Sobrepeso"),
    OBESE_1("Obesidade grau I"),
    OBESE_2("Obesidade grau II"),
    OBESE_3("Obesidade grau III")
}

data class BmiResult(
    val value: Double,
    val category: BmiCategory
)

/**
 * Classificação estimada de % de gordura corporal (referência ACE / US Navy).
 */
enum class BodyFatCategory(val labelPtBr: String) {
    ESSENTIAL("Essencial"),
    ATHLETIC("Atlético"),
    FITNESS("Fitness"),
    ACCEPTABLE("Aceitável"),
    HIGH("Elevado")
}

data class BodyFatResult(
    val percentage: Double,
    val category: BodyFatCategory,
    val leanMassKg: Double?,
    val fatMassKg: Double?,
    val usedHipMeasurement: Boolean
)

/**
 * Classificação da Relação Cintura-Altura (RCA = cintura / altura).
 */
enum class WaistHeightCategory(val labelPtBr: String) {
    UNDER("Abaixo do ideal"),
    HEALTHY("Saudável"),
    ATTENTION("Atenção"),
    HIGH_RISK("Risco elevado")
}

data class WaistHeightResult(
    val ratio: Double,
    val category: WaistHeightCategory
)

/**
 * Resumo automático dos últimos 30 dias ("Seu mês no Mashle").
 */
data class MonthlySummary(
    val weightCount: Int,
    val averageWeightKg: Double?,
    val minWeightKg: Double?,
    val maxWeightKg: Double?,
    val weightChangeKg: Double?,
    val previous30dAverageKg: Double?,
    val activeDaysCount: Int,
    val waistChangeCm: Double?
)

/**
 * Resultado do progresso entre o peso inicial registrado, o peso atual e a meta.
 */
data class GoalProgressResult(
    val startWeightKg: Double,
    val currentWeightKg: Double,
    val targetWeightKg: Double,
    val remainingKg: Double,
    val progressFraction: Float,
    val isGoalReached: Boolean,
    val isLosingGoal: Boolean
)

/**
 * Situação do ritmo semanal em relação à meta de peso.
 */
enum class GoalPaceStatus(val labelPtBr: String) {
    REACHED("Meta atingida!"),
    ON_TRACK("Ritmo saudável"),
    TOO_FAST("Ritmo acelerado"),
    PLATEAU("Ritmo estável (platô)"),
    AWAY_FROM_GOAL("Direção oposta à meta"),
    INSUFFICIENT_DATA("Coletando tendência")
}

/**
 * Projeção inteligente de ritmo semanal e previsão estimada da data da meta.
 */
data class GoalProjectionResult(
    val weeklyRateKg: Double?,
    val estimatedDaysToGoal: Int?,
    val estimatedTargetEpochMillis: Long?,
    val paceStatus: GoalPaceStatus
)

/**
 * Comparação de uma medida corporal específica entre o primeiro e o último registro.
 */
data class MeasurementDeltaItem(
    val type: BodyMeasurementType,
    val startCm: Double,
    val currentCm: Double,
    val deltaCm: Double
)

/**
 * Comparativo geral "Dia 1 vs. Agora" (peso, IMC e medidas corporais).
 */
data class BeforeAfterComparison(
    val startEpochMillis: Long,
    val currentEpochMillis: Long,
    val daysElapsed: Int,
    val startWeightKg: Double?,
    val currentWeightKg: Double?,
    val weightDeltaKg: Double?,
    val startBmi: Double?,
    val currentBmi: Double?,
    val measurementDeltas: List<MeasurementDeltaItem>
)

/**
 * Filtros de período para os gráficos de evolução na tela inicial.
 */
enum class ChartPeriod(val labelPtBr: String, val days: Int?) {
    DAYS_7("7 dias", 7),
    DAYS_30("30 dias", 30),
    MONTHS_3("3 meses", 90),
    ALL("Tudo", null)
}

/**
 * Tipos de medidas corporais suportados no gráfico de evolução de medidas.
 */
enum class BodyMeasurementType(val labelPtBr: String) {
    WAIST("Cintura"),
    HIP("Quadril"),
    CHEST("Peito"),
    ARM("Braço"),
    THIGH("Coxa"),
    NECK("Pescoço");

    fun extractCm(entry: MeasurementEntry): Double? = when (this) {
        WAIST -> entry.waistCm
        HIP -> entry.hipCm
        CHEST -> entry.chestCm
        ARM -> entry.armCm
        THIGH -> entry.thighCm
        NECK -> entry.neckCm
    }
}

/**
 * Ponto normalizado para gráficos interativos (peso ou medidas corporais),
 * com suporte opcional à linha de tendência (média móvel de 7 dias).
 */
data class ChartDataPoint(
    val id: Long,
    val value: Double,
    val recordedAtEpochMillis: Long,
    val trendValue: Double? = null
)

/**
 * Regras puras de negócio para IMC, progresso até a meta, composição corporal (US Navy),
 * relação cintura-altura, resumo mensal, filtragem de gráficos e tendência por média móvel.
 */
object HealthMetricsCalculator {

    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    private const val GOAL_TOLERANCE_KG = 0.1

    /**
     * Calcula o IMC = peso (kg) / altura (m)^2.
     */
    fun calculateBmi(weightKg: Double, heightCm: Double): BmiResult? {
        if (!weightKg.isFinite() || !heightCm.isFinite() || weightKg <= 0.0 || heightCm <= 0.0) {
            return null
        }
        val heightMeters = heightCm / 100.0
        val bmi = weightKg / (heightMeters * heightMeters)
        if (!bmi.isFinite()) return null

        val category = when {
            bmi < 18.5 -> BmiCategory.UNDERWEIGHT
            bmi < 25.0 -> BmiCategory.NORMAL
            bmi < 30.0 -> BmiCategory.OVERWEIGHT
            bmi < 35.0 -> BmiCategory.OBESE_1
            bmi < 40.0 -> BmiCategory.OBESE_2
            else -> BmiCategory.OBESE_3
        }
        return BmiResult(value = bmi, category = category)
    }

    /**
     * Estima o percentual de gordura corporal pela fórmula da Marinha Americana (US Navy)
     * utilizando medidas em centímetros (altura, cintura, pescoço e quadril para sexo feminino).
     */
    fun calculateUsNavyBodyFat(
        sex: Sex,
        heightCm: Double,
        waistCm: Double?,
        neckCm: Double?,
        hipCm: Double?,
        latestWeightKg: Double? = null
    ): BodyFatResult? {
        if (!heightCm.isFinite() || heightCm <= 50.0) return null
        if (waistCm == null || neckCm == null || !waistCm.isFinite() || !neckCm.isFinite()) return null
        if (waistCm <= 0.0 || neckCm <= 0.0) return null

        val useFemaleFormula = sex == Sex.FEMALE || (sex == Sex.OTHER && hipCm != null && hipCm > 0.0)
        val rawPercent = if (useFemaleFormula) {
            val hip = hipCm ?: return null
            if (!hip.isFinite() || hip <= 0.0) return null
            val diff = waistCm + hip - neckCm
            if (diff <= 1.0) return null
            val denom = 1.29579 - 0.35004 * log10(diff) + 0.22100 * log10(heightCm)
            if (denom <= 0.0) return null
            (495.0 / denom) - 450.0
        } else {
            val diff = waistCm - neckCm
            if (diff <= 1.0) return null
            val denom = 1.0324 - 0.19077 * log10(diff) + 0.15456 * log10(heightCm)
            if (denom <= 0.0) return null
            (495.0 / denom) - 450.0
        }

        if (!rawPercent.isFinite() || rawPercent < 2.0 || rawPercent > 65.0) return null

        val category = if (useFemaleFormula) {
            when {
                rawPercent < 14.0 -> BodyFatCategory.ESSENTIAL
                rawPercent < 21.0 -> BodyFatCategory.ATHLETIC
                rawPercent < 25.0 -> BodyFatCategory.FITNESS
                rawPercent < 32.0 -> BodyFatCategory.ACCEPTABLE
                else -> BodyFatCategory.HIGH
            }
        } else {
            when {
                rawPercent < 6.0 -> BodyFatCategory.ESSENTIAL
                rawPercent < 14.0 -> BodyFatCategory.ATHLETIC
                rawPercent < 18.0 -> BodyFatCategory.FITNESS
                rawPercent < 25.0 -> BodyFatCategory.ACCEPTABLE
                else -> BodyFatCategory.HIGH
            }
        }

        val fatMassKg = latestWeightKg?.takeIf { it.isFinite() && it > 0.0 }?.let { it * (rawPercent / 100.0) }
        val leanMassKg = latestWeightKg?.takeIf { it.isFinite() && it > 0.0 }?.let { it - (fatMassKg ?: 0.0) }

        return BodyFatResult(
            percentage = rawPercent,
            category = category,
            leanMassKg = leanMassKg,
            fatMassKg = fatMassKg,
            usedHipMeasurement = useFemaleFormula
        )
    }

    /**
     * Calcula a Relação Cintura-Altura (RCA = cintura / altura).
     * Valores entre 0,40 e 0,49 indicam faixa saudável segundo diretrizes clínicas.
     */
    fun calculateWaistToHeightRatio(waistCm: Double?, heightCm: Double): WaistHeightResult? {
        if (waistCm == null || !waistCm.isFinite() || !heightCm.isFinite() || waistCm <= 0.0 || heightCm <= 0.0) {
            return null
        }
        val ratio = waistCm / heightCm
        if (!ratio.isFinite()) return null

        val category = when {
            ratio < 0.40 -> WaistHeightCategory.UNDER
            ratio < 0.50 -> WaistHeightCategory.HEALTHY
            ratio < 0.55 -> WaistHeightCategory.ATTENTION
            else -> WaistHeightCategory.HIGH_RISK
        }
        return WaistHeightResult(ratio = ratio, category = category)
    }

    /**
     * Calcula o resumo automático dos últimos 30 dias ("Seu mês no Mashle"),
     * comparando com os 30 dias anteriores quando houver histórico.
     */
    fun calculateMonthlySummary(
        weights: List<WeightEntry>,
        measurements: List<MeasurementEntry>,
        nowEpochMillis: Long = DateTimeUtils.nowEpochMillis()
    ): MonthlySummary {
        val cutoff30 = nowEpochMillis - (30L * MILLIS_PER_DAY)
        val cutoff60 = nowEpochMillis - (60L * MILLIS_PER_DAY)

        val last30Weights = weights
            .filter { it.recordedAtEpochMillis >= cutoff30 }
            .sortedBy { it.recordedAtEpochMillis }

        val prev30Weights = weights
            .filter { it.recordedAtEpochMillis in cutoff60 until cutoff30 }

        val last30Measurements = measurements
            .filter { it.recordedAtEpochMillis >= cutoff30 }
            .sortedBy { it.recordedAtEpochMillis }

        val avgWeight = last30Weights.takeIf { it.isNotEmpty() }?.map { it.weightKg }?.average()
        val prevAvgWeight = prev30Weights.takeIf { it.isNotEmpty() }?.map { it.weightKg }?.average()
        val minWeight = last30Weights.minOfOrNull { it.weightKg }
        val maxWeight = last30Weights.maxOfOrNull { it.weightKg }
        val weightChange = if (last30Weights.size >= 2) {
            last30Weights.last().weightKg - last30Weights.first().weightKg
        } else {
            null
        }

        val activeDays = buildSet {
            last30Weights.forEach { add(it.recordedAtEpochMillis / MILLIS_PER_DAY) }
            last30Measurements.forEach { add(it.recordedAtEpochMillis / MILLIS_PER_DAY) }
        }.size

        val waistValues = last30Measurements.mapNotNull { it.waistCm }
        val waistChange = if (waistValues.size >= 2) {
            waistValues.last() - waistValues.first()
        } else {
            null
        }

        return MonthlySummary(
            weightCount = last30Weights.size,
            averageWeightKg = avgWeight,
            minWeightKg = minWeight,
            maxWeightKg = maxWeight,
            weightChangeKg = weightChange,
            previous30dAverageKg = prevAvgWeight,
            activeDaysCount = activeDays,
            waistChangeCm = waistChange
        )
    }

    /**
     * Calcula o progresso percentual (0.0 a 1.0) entre o primeiro peso registrado e a meta.
     */
    fun calculateGoalProgress(
        startWeightKg: Double,
        currentWeightKg: Double,
        targetWeightKg: Double
    ): GoalProgressResult {
        val diffFromTarget = abs(currentWeightKg - targetWeightKg)
        val totalDistance = targetWeightKg - startWeightKg
        val isLosingGoal = targetWeightKg < startWeightKg

        if (abs(totalDistance) < GOAL_TOLERANCE_KG) {
            val reached = diffFromTarget <= GOAL_TOLERANCE_KG
            return GoalProgressResult(
                startWeightKg = startWeightKg,
                currentWeightKg = currentWeightKg,
                targetWeightKg = targetWeightKg,
                remainingKg = if (reached) 0.0 else diffFromTarget,
                progressFraction = if (reached) 1f else 0f,
                isGoalReached = reached,
                isLosingGoal = currentWeightKg > targetWeightKg
            )
        }

        val moved = currentWeightKg - startWeightKg
        val rawFraction = (moved / totalDistance).toFloat()
        val passedOrReached = diffFromTarget <= GOAL_TOLERANCE_KG || rawFraction >= 1f

        return GoalProgressResult(
            startWeightKg = startWeightKg,
            currentWeightKg = currentWeightKg,
            targetWeightKg = targetWeightKg,
            remainingKg = if (passedOrReached) 0.0 else diffFromTarget,
            progressFraction = if (passedOrReached) 1f else rawFraction.coerceIn(0f, 1f),
            isGoalReached = passedOrReached,
            isLosingGoal = isLosingGoal
        )
    }

    /**
     * Filtra os registros de peso pelo período selecionado e devolve ordenados
     * do mais antigo para o mais recente.
     */
    fun filterWeightsForChart(
        entries: List<WeightEntry>,
        period: ChartPeriod,
        nowEpochMillis: Long = DateTimeUtils.nowEpochMillis()
    ): List<WeightEntry> {
        val filtered = if (period.days == null) {
            entries
        } else {
            val cutoff = nowEpochMillis - (period.days.toLong() * MILLIS_PER_DAY)
            entries.filter { it.recordedAtEpochMillis >= cutoff }
        }
        return filtered.sortedBy { it.recordedAtEpochMillis }
    }

    /**
     * Calcula a média móvel em janela deslizante de [windowDays] dias (padrão: 7 dias).
     */
    fun calculateMovingAverageTrend(
        allEntries: List<WeightEntry>,
        windowDays: Int = 7
    ): Map<Long, Double> {
        if (allEntries.isEmpty() || windowDays <= 0) return emptyMap()
        val ascending = allEntries.sortedBy { it.recordedAtEpochMillis }
        val windowMs = windowDays.toLong() * MILLIS_PER_DAY
        val result = LinkedHashMap<Long, Double>(ascending.size)

        var startIdx = 0
        var sum = 0.0
        for (i in ascending.indices) {
            val current = ascending[i]
            sum += current.weightKg
            val minTime = current.recordedAtEpochMillis - windowMs
            while (startIdx < i && ascending[startIdx].recordedAtEpochMillis < minTime) {
                sum -= ascending[startIdx].weightKg
                startIdx++
            }
            val count = (i - startIdx + 1).coerceAtLeast(1)
            result[current.id] = sum / count
        }
        return result
    }

    /**
     * Monta a série completa de pontos de peso para o período selecionado.
     */
    fun buildWeightChartPoints(
        allEntries: List<WeightEntry>,
        period: ChartPeriod,
        nowEpochMillis: Long = DateTimeUtils.nowEpochMillis()
    ): List<ChartDataPoint> {
        val trendById = calculateMovingAverageTrend(allEntries, windowDays = 7)
        val filtered = filterWeightsForChart(allEntries, period, nowEpochMillis)
        return filtered.map { entry ->
            ChartDataPoint(
                id = entry.id,
                value = entry.weightKg,
                recordedAtEpochMillis = entry.recordedAtEpochMillis,
                trendValue = trendById[entry.id]
            )
        }
    }

    /**
     * Monta a série de pontos de uma medida corporal específica (em cm).
     */
    fun buildMeasurementChartPoints(
        allMeasurements: List<MeasurementEntry>,
        type: BodyMeasurementType,
        period: ChartPeriod,
        nowEpochMillis: Long = DateTimeUtils.nowEpochMillis()
    ): List<ChartDataPoint> {
        val cutoff = period.days?.let { nowEpochMillis - (it.toLong() * MILLIS_PER_DAY) }
        return allMeasurements
            .asSequence()
            .filter { cutoff == null || it.recordedAtEpochMillis >= cutoff }
            .mapNotNull { entry ->
                val valueCm = type.extractCm(entry) ?: return@mapNotNull null
                ChartDataPoint(
                    id = entry.id,
                    value = valueCm,
                    recordedAtEpochMillis = entry.recordedAtEpochMillis
                )
            }
            .sortedBy { it.recordedAtEpochMillis }
            .toList()
    }

    /**
     * Calcula o ritmo semanal real (via regressão linear sobre os registros recentes de até 28 dias)
     * e estima quantos dias/data faltam para atingir [targetWeightKg].
     */
    fun calculateGoalProjection(
        weights: List<WeightEntry>,
        targetWeightKg: Double,
        nowEpochMillis: Long = DateTimeUtils.nowEpochMillis()
    ): GoalProjectionResult {
        if (weights.isEmpty()) {
            return GoalProjectionResult(null, null, null, GoalPaceStatus.INSUFFICIENT_DATA)
        }
        val ascending = weights.sortedBy { it.recordedAtEpochMillis }
        val latest = ascending.last()
        val diffToTarget = targetWeightKg - latest.weightKg

        if (abs(diffToTarget) <= GOAL_TOLERANCE_KG) {
            return GoalProjectionResult(
                weeklyRateKg = 0.0,
                estimatedDaysToGoal = 0,
                estimatedTargetEpochMillis = nowEpochMillis,
                paceStatus = GoalPaceStatus.REACHED
            )
        }

        val cutoff28 = nowEpochMillis - (28L * MILLIS_PER_DAY)
        val recent = ascending.filter { it.recordedAtEpochMillis >= cutoff28 }
            .takeIf { it.size >= 2 }
            ?: ascending.takeLast(4)

        if (recent.size < 2) {
            return GoalProjectionResult(null, null, null, GoalPaceStatus.INSUFFICIENT_DATA)
        }

        val spanDays = (recent.last().recordedAtEpochMillis - recent.first().recordedAtEpochMillis).toDouble() / MILLIS_PER_DAY.toDouble()
        if (spanDays < 2.0) {
            return GoalProjectionResult(null, null, null, GoalPaceStatus.INSUFFICIENT_DATA)
        }

        // Regressão linear (mínimos quadrados) em dias -> kg/dia para suavizar oscilações isoladas
        val origin = recent.first().recordedAtEpochMillis
        val xs = recent.map { (it.recordedAtEpochMillis - origin).toDouble() / MILLIS_PER_DAY.toDouble() }
        val ys = recent.map { it.weightKg }
        val meanX = xs.average()
        val meanY = ys.average()

        var numerator = 0.0
        var denominator = 0.0
        for (i in xs.indices) {
            val dx = xs[i] - meanX
            numerator += dx * (ys[i] - meanY)
            denominator += dx * dx
        }
        if (denominator <= 0.0) {
            return GoalProjectionResult(null, null, null, GoalPaceStatus.INSUFFICIENT_DATA)
        }

        val kgPerDay = numerator / denominator
        val weeklyRateKg = kgPerDay * 7.0
        val movingTowardGoal = (diffToTarget < 0 && kgPerDay < 0) || (diffToTarget > 0 && kgPerDay > 0)

        if (abs(weeklyRateKg) < 0.05) {
            return GoalProjectionResult(
                weeklyRateKg = weeklyRateKg,
                estimatedDaysToGoal = null,
                estimatedTargetEpochMillis = null,
                paceStatus = GoalPaceStatus.PLATEAU
            )
        }

        if (!movingTowardGoal) {
            return GoalProjectionResult(
                weeklyRateKg = weeklyRateKg,
                estimatedDaysToGoal = null,
                estimatedTargetEpochMillis = null,
                paceStatus = GoalPaceStatus.AWAY_FROM_GOAL
            )
        }

        val rawDays = abs(diffToTarget / kgPerDay).roundToInt().coerceAtLeast(1)
        val estimatedDays = rawDays.takeIf { it <= 730 }
        val estimatedEpoch = estimatedDays?.let { nowEpochMillis + (it.toLong() * MILLIS_PER_DAY) }
        val status = if (abs(weeklyRateKg) > 1.1) GoalPaceStatus.TOO_FAST else GoalPaceStatus.ON_TRACK

        return GoalProjectionResult(
            weeklyRateKg = weeklyRateKg,
            estimatedDaysToGoal = estimatedDays,
            estimatedTargetEpochMillis = estimatedEpoch,
            paceStatus = status
        )
    }

    /**
     * Monta o comparativo "Dia 1 vs. Agora" usando o primeiro e o último registro de peso,
     * IMC e cada medida corporal com pelo menos 2 lançamentos.
     */
    fun calculateBeforeAfterComparison(
        profile: UserProfile?,
        weights: List<WeightEntry>,
        measurements: List<MeasurementEntry>
    ): BeforeAfterComparison? {
        val weightsAsc = weights.sortedBy { it.recordedAtEpochMillis }
        val measurementsAsc = measurements.sortedBy { it.recordedAtEpochMillis }

        val hasWeightComparison = weightsAsc.size >= 2
        val measurementDeltas = BodyMeasurementType.entries.mapNotNull { type ->
            val values = measurementsAsc.mapNotNull { entry ->
                type.extractCm(entry)?.let { entry.recordedAtEpochMillis to it }
            }
            if (values.size < 2) return@mapNotNull null
            val firstVal = values.first().second
            val lastVal = values.last().second
            MeasurementDeltaItem(
                type = type,
                startCm = firstVal,
                currentCm = lastVal,
                deltaCm = lastVal - firstVal
            )
        }

        if (!hasWeightComparison && measurementDeltas.isEmpty()) return null

        val allTimestamps = buildList {
            if (hasWeightComparison) {
                add(weightsAsc.first().recordedAtEpochMillis)
                add(weightsAsc.last().recordedAtEpochMillis)
            }
            if (measurementsAsc.size >= 2) {
                add(measurementsAsc.first().recordedAtEpochMillis)
                add(measurementsAsc.last().recordedAtEpochMillis)
            }
        }
        val startEpoch = allTimestamps.min()
        val currentEpoch = allTimestamps.max()
        val daysElapsed = ((currentEpoch - startEpoch) / MILLIS_PER_DAY).toInt().coerceAtLeast(0)

        val startWeight = if (hasWeightComparison) weightsAsc.first().weightKg else null
        val currentWeight = if (hasWeightComparison) weightsAsc.last().weightKg else null
        val weightDelta = if (startWeight != null && currentWeight != null) currentWeight - startWeight else null

        val startBmi = if (startWeight != null && profile != null) {
            calculateBmi(startWeight, profile.heightCm)?.value
        } else {
            null
        }
        val currentBmi = if (currentWeight != null && profile != null) {
            calculateBmi(currentWeight, profile.heightCm)?.value
        } else {
            null
        }

        return BeforeAfterComparison(
            startEpochMillis = startEpoch,
            currentEpochMillis = currentEpoch,
            daysElapsed = daysElapsed,
            startWeightKg = startWeight,
            currentWeightKg = currentWeight,
            weightDeltaKg = weightDelta,
            startBmi = startBmi,
            currentBmi = currentBmi,
            measurementDeltas = measurementDeltas
        )
    }
}

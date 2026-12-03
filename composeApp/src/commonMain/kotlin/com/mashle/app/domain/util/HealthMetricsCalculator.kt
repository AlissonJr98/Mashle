package com.mashle.app.domain.util

import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import kotlin.math.abs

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
 * Regras puras de negócio para IMC, progresso até a meta, filtragem de gráficos
 * e tendência por média móvel.
 */
object HealthMetricsCalculator {

    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    private const val GOAL_TOLERANCE_KG = 0.1

    /**
     * Calcula o IMC = peso (kg) / altura (m)^2.
     * Retorna null se peso ou altura forem inválidos (<= 0 ou não finitos).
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
     * Calcula o progresso percentual (0.0 a 1.0) entre o primeiro peso registrado e a meta.
     * Funciona tanto para quem quer perder peso quanto para quem quer ganhar peso.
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
     * do mais antigo para o mais recente (da esquerda para a direita no gráfico).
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
     * Calcula a média móvel em janela deslizante de [windowDays] dias (padrão: 7 dias)
     * sobre todos os registros ordenados cronologicamente, suavizando oscilações diárias.
     * Retorna mapa `entryId -> média em kg`.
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
     * Monta a série completa de pontos de peso para o período selecionado,
     * já enriquecida com a média móvel de 7 dias calculada sobre o histórico completo.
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
     * Monta a série de pontos de uma medida corporal específica (em cm) para o período escolhido.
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
}

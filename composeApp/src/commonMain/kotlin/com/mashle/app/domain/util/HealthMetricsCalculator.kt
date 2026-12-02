package com.mashle.app.domain.util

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
 * Filtros de período para o gráfico de evolução na tela inicial.
 */
enum class ChartPeriod(val labelPtBr: String, val days: Int?) {
    DAYS_7("7 dias", 7),
    DAYS_30("30 dias", 30),
    MONTHS_3("3 meses", 90),
    ALL("Tudo", null)
}

/**
 * Regras puras de negócio para IMC, progresso até a meta e filtragem do gráfico.
 * Fica na camada domain para ser 100% testável sem precisar de interface ou Android.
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

        // Se o peso inicial já era igual à meta (ou dentro da tolerância)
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
}

package com.mashle.app.domain.util

import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import kotlin.math.abs

enum class SmartInsightTone {
    POSITIVE,
    INFO,
    ATTENTION
}

data class SmartInsight(
    val id: String,
    val title: String,
    val description: String,
    val tone: SmartInsightTone
)

/**
 * Motor local de insights inteligentes do Mashle:
 * - Detecta platô de peso nos últimos 14–21 dias e cruza com redução de cintura (recomposição corporal).
 * - Identifica diferença média entre registros "Em jejum / Manhã" e "Noite / Após refeição".
 * - Destaca constância recente ou lembra de atualizar medidas corporais.
 */
object SmartInsightsCalculator {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun buildInsights(
        weightsDesc: List<WeightEntry>,
        measurementsDesc: List<MeasurementEntry>,
        weightUnit: WeightUnit,
        lengthUnit: LengthUnit,
        nowEpochMillis: Long = DateTimeUtils.nowEpochMillis()
    ): List<SmartInsight> {
        if (weightsDesc.isEmpty()) return emptyList()

        val insights = mutableListOf<SmartInsight>()

        // 1. Detector de platô & recomposição corporal (últimos 21 dias)
        detectPlateauOrRecompInsight(
            weightsDesc = weightsDesc,
            measurementsDesc = measurementsDesc,
            lengthUnit = lengthUnit,
            nowEpochMillis = nowEpochMillis
        )?.let(insights::add)

        // 2. Comparativo por tags de contexto (Jejum/Manhã vs. Noite/Após refeição)
        detectTagVarianceInsight(
            weightsDesc = weightsDesc,
            weightUnit = weightUnit,
            nowEpochMillis = nowEpochMillis
        )?.let(insights::add)

        // 3. Constância recente ou lembrete gentil de medidas
        detectHabitInsight(
            weightsDesc = weightsDesc,
            measurementsDesc = measurementsDesc,
            nowEpochMillis = nowEpochMillis
        )?.let(insights::add)

        return insights.take(3)
    }

    private fun detectPlateauOrRecompInsight(
        weightsDesc: List<WeightEntry>,
        measurementsDesc: List<MeasurementEntry>,
        lengthUnit: LengthUnit,
        nowEpochMillis: Long
    ): SmartInsight? {
        val cutoff21d = nowEpochMillis - (21L * DAY_MS)
        val recentAsc = weightsDesc
            .filter { it.recordedAtEpochMillis >= cutoff21d }
            .sortedBy { it.recordedAtEpochMillis }

        if (recentAsc.size < 4) return null

        val spanDays = (recentAsc.last().recordedAtEpochMillis - recentAsc.first().recordedAtEpochMillis) / DAY_MS
        if (spanDays < 12L) return null

        val minWeight = recentAsc.minOf { it.weightKg }
        val maxWeight = recentAsc.maxOf { it.weightKg }
        val netDelta = abs(recentAsc.last().weightKg - recentAsc.first().weightKg)

        // Platô: variação líquida <= 0,35 kg e amplitude total <= 0,8 kg em pelo menos 12 dias
        if (netDelta > 0.35 || (maxWeight - minWeight) > 0.8) return null

        val cutoff35d = nowEpochMillis - (35L * DAY_MS)
        val recentWaists = measurementsDesc
            .filter { it.recordedAtEpochMillis >= cutoff35d && it.waistCm != null }
            .sortedBy { it.recordedAtEpochMillis }

        val waistDeltaCm = if (recentWaists.size >= 2) {
            (recentWaists.last().waistCm ?: 0.0) - (recentWaists.first().waistCm ?: 0.0)
        } else {
            null
        }

        return if (waistDeltaCm != null && waistDeltaCm <= -0.8) {
            val waistLost = UnitConverter.formatLength(abs(waistDeltaCm), lengthUnit)
            SmartInsight(
                id = "recomp_detected",
                title = "Sinal de recomposição corporal!",
                description = "Seu peso ficou estável nos últimos dias, mas sua cintura reduziu $waistLost. Mesmo com a balança parada, seu corpo está evoluindo!",
                tone = SmartInsightTone.POSITIVE
            )
        } else {
            SmartInsight(
                id = "plateau_detected",
                title = "Possível platô detectado",
                description = "Seu peso oscilou muito pouco nos últimos $spanDays dias. Platôs são normais — confira suas medidas de cintura, hidratação e rotina de sono.",
                tone = SmartInsightTone.ATTENTION
            )
        }
    }

    private fun detectTagVarianceInsight(
        weightsDesc: List<WeightEntry>,
        weightUnit: WeightUnit,
        nowEpochMillis: Long
    ): SmartInsight? {
        val cutoff60d = nowEpochMillis - (60L * DAY_MS)
        val recent = weightsDesc.filter { it.recordedAtEpochMillis >= cutoff60d }
        if (recent.size < 4) return null

        val morningWeights = mutableListOf<Double>()
        val eveningWeights = mutableListOf<Double>()

        recent.forEach { entry ->
            val tags = WeightContextTags.parse(entry.note).tags
            val isMorning = "Em jejum" in tags || "Manhã" in tags
            val isEvening = "Noite" in tags || "Após refeição" in tags
            if (isMorning && !isEvening) morningWeights.add(entry.weightKg)
            if (isEvening && !isMorning) eveningWeights.add(entry.weightKg)
        }

        if (morningWeights.size < 2 || eveningWeights.size < 2) return null

        val diffKg = eveningWeights.average() - morningWeights.average()
        if (abs(diffKg) < 0.35) return null

        val formattedDiff = UnitConverter.formatWeight(abs(diffKg), weightUnit)
        val relation = if (diffKg > 0) "mais leves" else "mais altos"
        return SmartInsight(
            id = "tag_timing_variance",
            title = "Horário da pesagem influencia seu gráfico",
            description = "Seus registros em jejum/manhã ficam em média $formattedDiff $relation que à noite/após refeição. Pesar sempre no mesmo horário deixa a tendência mais precisa.",
            tone = SmartInsightTone.INFO
        )
    }

    private fun detectHabitInsight(
        weightsDesc: List<WeightEntry>,
        measurementsDesc: List<MeasurementEntry>,
        nowEpochMillis: Long
    ): SmartInsight? {
        val cutoff14d = nowEpochMillis - (14L * DAY_MS)
        val weightsLast14d = weightsDesc.count { it.recordedAtEpochMillis >= cutoff14d }

        val latestMeasurementAt = measurementsDesc.firstOrNull()?.recordedAtEpochMillis
        val daysSinceMeasurement = latestMeasurementAt?.let { (nowEpochMillis - it) / DAY_MS }

        return when {
            weightsLast14d >= 5 && (daysSinceMeasurement == null || daysSinceMeasurement >= 21L) -> {
                SmartInsight(
                    id = "update_measurements_nudge",
                    title = "Que tal atualizar suas medidas?",
                    description = "Você está firme nas pesagens, mas faz tempo que não registra cintura ou outras medidas. A fita métrica mostra evoluções que a balança esconde.",
                    tone = SmartInsightTone.INFO
                )
            }
            weightsLast14d >= 6 -> {
                SmartInsight(
                    id = "strong_consistency_14d",
                    title = "Constância excelente!",
                    description = "Você registrou $weightsLast14d pesagens nos últimos 14 dias. Quanto mais regular o acompanhamento, mais confiável fica sua previsão da meta.",
                    tone = SmartInsightTone.POSITIVE
                )
            }
            else -> null
        }
    }
}

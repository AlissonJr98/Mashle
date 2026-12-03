package com.mashle.app.domain.util

import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry

/**
 * Dados estruturados para geração local do relatório em PDF (nutricionista/médico/backup).
 */
data class PdfReportData(
    val title: String,
    val generatedAtLabel: String,
    val userName: String,
    val profileSummaryLines: List<String>,
    val healthHighlightsLines: List<String>,
    val weightHeader: String,
    val weightRows: List<String>,
    val measurementHeader: String,
    val measurementRows: List<String>
)

/**
 * Formatador multiplataforma (100% puro e testável) para exportação local em CSV e PDF.
 */
object ReportFormatter {

    /**
     * Gera um arquivo CSV com BOM UTF-8 (abre com acentos corretos no Excel/Sheets)
     * contendo histórico de peso e medidas corporais nas unidades preferidas do usuário.
     */
    fun buildCsv(
        profile: UserProfile?,
        weightsDesc: List<WeightEntry>,
        measurementsDesc: List<MeasurementEntry>,
        preferences: AppPreferences,
        nowEpochMillis: Long = DateTimeUtils.nowEpochMillis()
    ): String {
        val wUnit = preferences.weightUnit
        val lUnit = preferences.lengthUnit
        val sb = StringBuilder()
        // BOM UTF-8 para compatibilidade com Excel em português
        sb.append('\uFEFF')

        sb.appendLine("MASHLE - RELATORIO CORPORAL")
        sb.appendLine("Gerado em;${DateTimeUtils.formatDateTimeBr(nowEpochMillis)}")
        if (profile != null) {
            sb.appendLine("Nome;${escapeCsv(profile.name)}")
            sb.appendLine("Altura (${lUnit.symbol});${UnitConverter.formatDecimal(UnitConverter.toDisplayLength(profile.heightCm, lUnit), 1)}")
            sb.appendLine("Meta de peso (${wUnit.symbol});${UnitConverter.formatDecimal(UnitConverter.toDisplayWeight(profile.targetWeightKg, wUnit), 1)}")
        }
        sb.appendLine()

        sb.appendLine("HISTORICO DE PESO")
        sb.appendLine("Data e hora;Peso (${wUnit.symbol});Nota")
        weightsDesc.forEach { entry ->
            val date = DateTimeUtils.formatDateTimeBr(entry.recordedAtEpochMillis)
            val valStr = UnitConverter.formatDecimal(UnitConverter.toDisplayWeight(entry.weightKg, wUnit), 1)
            val note = escapeCsv(entry.note.orEmpty())
            sb.appendLine("$date;$valStr;$note")
        }
        sb.appendLine()

        sb.appendLine("HISTORICO DE MEDIDAS CORPORAIS (${lUnit.symbol})")
        sb.appendLine("Data e hora;Cintura;Quadril;Peito;Braco;Coxa;Pescoco")
        measurementsDesc.forEach { m ->
            val date = DateTimeUtils.formatDateTimeBr(m.recordedAtEpochMillis)
            fun fmt(cm: Double?): String = cm?.let {
                UnitConverter.formatDecimal(UnitConverter.toDisplayLength(it, lUnit), 1)
            }.orEmpty()
            sb.appendLine("$date;${fmt(m.waistCm)};${fmt(m.hipCm)};${fmt(m.chestCm)};${fmt(m.armCm)};${fmt(m.thighCm)};${fmt(m.neckCm)}")
        }

        return sb.toString()
    }

    /**
     * Monta o conteúdo organizado para renderização no documento PDF A4.
     */
    fun buildPdfReportData(
        profile: UserProfile?,
        weightsDesc: List<WeightEntry>,
        measurementsDesc: List<MeasurementEntry>,
        preferences: AppPreferences,
        nowEpochMillis: Long = DateTimeUtils.nowEpochMillis()
    ): PdfReportData {
        val wUnit = preferences.weightUnit
        val lUnit = preferences.lengthUnit
        val latestWeight = weightsDesc.firstOrNull()
        val latestMeasurement = measurementsDesc.firstOrNull()

        val profileLines = buildList {
            if (profile != null) {
                add("Nome: ${profile.name}")
                add("Altura: ${UnitConverter.formatLength(profile.heightCm, lUnit)}  |  Meta: ${UnitConverter.formatWeight(profile.targetWeightKg, wUnit)}")
            }
            if (latestWeight != null) {
                add("Último peso: ${UnitConverter.formatWeight(latestWeight.weightKg, wUnit)} (${DateTimeUtils.formatDateTimeBr(latestWeight.recordedAtEpochMillis)})")
            }
            add("Total de registros: ${weightsDesc.size} pesos e ${measurementsDesc.size} medidas")
        }

        val highlights = buildList {
            if (profile != null && latestWeight != null) {
                HealthMetricsCalculator.calculateBmi(latestWeight.weightKg, profile.heightCm)?.let { bmi ->
                    add("IMC atual: ${UnitConverter.formatDecimal(bmi.value, 1)} (${bmi.category.labelPtBr})")
                }
            }
            if (profile != null && latestMeasurement != null) {
                HealthMetricsCalculator.calculateUsNavyBodyFat(
                    sex = profile.sex,
                    heightCm = profile.heightCm,
                    waistCm = latestMeasurement.waistCm,
                    neckCm = latestMeasurement.neckCm,
                    hipCm = latestMeasurement.hipCm,
                    latestWeightKg = latestWeight?.weightKg
                )?.let { bf ->
                    val leanStr = bf.leanMassKg?.let { " | Massa magra est.: ${UnitConverter.formatWeight(it, wUnit)}" }.orEmpty()
                    add("% Gordura est. (US Navy): ${UnitConverter.formatDecimal(bf.percentage, 1)}% (${bf.category.labelPtBr})$leanStr")
                }

                HealthMetricsCalculator.calculateWaistToHeightRatio(latestMeasurement.waistCm, profile.heightCm)?.let { rca ->
                    add("Relação Cintura-Altura: ${UnitConverter.formatDecimal(rca.ratio, 2)} (${rca.category.labelPtBr})")
                }
            }

            val monthly = HealthMetricsCalculator.calculateMonthlySummary(weightsDesc, measurementsDesc, nowEpochMillis)
            if (monthly.averageWeightKg != null) {
                val avgStr = UnitConverter.formatWeight(monthly.averageWeightKg, wUnit)
                val minStr = monthly.minWeightKg?.let { UnitConverter.formatWeight(it, wUnit) } ?: "-"
                val maxStr = monthly.maxWeightKg?.let { UnitConverter.formatWeight(it, wUnit) } ?: "-"
                add("Últimos 30 dias: Média $avgStr | Mín $minStr | Máx $maxStr | ${monthly.activeDaysCount} dia(s) ativo(s)")
            }
        }

        val weightRows = weightsDesc.take(40).map { entry ->
            val date = DateTimeUtils.formatDateTimeBr(entry.recordedAtEpochMillis)
            val weight = UnitConverter.formatWeight(entry.weightKg, wUnit)
            val note = entry.note?.takeIf { it.isNotBlank() }?.let { " — ${it.take(48)}" }.orEmpty()
            "$date   |   $weight$note"
        }

        val measurementRows = measurementsDesc.take(25).map { m ->
            val date = DateTimeUtils.formatShortDateBr(m.recordedAtEpochMillis)
            val parts = buildList {
                m.waistCm?.let { add("Cint: ${UnitConverter.formatLength(it, lUnit)}") }
                m.hipCm?.let { add("Quad: ${UnitConverter.formatLength(it, lUnit)}") }
                m.chestCm?.let { add("Peito: ${UnitConverter.formatLength(it, lUnit)}") }
                m.armCm?.let { add("Braço: ${UnitConverter.formatLength(it, lUnit)}") }
                m.thighCm?.let { add("Coxa: ${UnitConverter.formatLength(it, lUnit)}") }
                m.neckCm?.let { add("Pesc: ${UnitConverter.formatLength(it, lUnit)}") }
            }
            "$date  |  ${parts.joinToString(" • ")}"
        }

        return PdfReportData(
            title = "Mashle — Relatório de Evolução Corporal",
            generatedAtLabel = "Gerado em ${DateTimeUtils.formatDateTimeBr(nowEpochMillis)}",
            userName = profile?.name ?: "Usuário Mashle",
            profileSummaryLines = profileLines,
            healthHighlightsLines = highlights,
            weightHeader = "Histórico de Peso (últimos ${weightRows.size} registros)",
            weightRows = weightRows,
            measurementHeader = "Histórico de Medidas Corporais (últimos ${measurementRows.size} registros)",
            measurementRows = measurementRows
        )
    }

    private fun escapeCsv(raw: String): String {
        val cleaned = raw.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(';') || cleaned.contains('"') || cleaned.contains(',')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}

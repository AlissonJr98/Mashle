package com.mashle.app.domain.util

import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

data class CsvImportResult(
    val weights: List<WeightEntry>,
    val measurements: List<MeasurementEntry>,
    val skippedRows: Int
)

/**
 * Parser multiplataforma (100% puro e testável) para importar backups CSV do próprio Mashle
 * ou planilhas simples (Excel / Google Sheets / outros apps de peso).
 */
object CsvImporter {

    private enum class Section { GENERIC, WEIGHTS, MEASUREMENTS }

    fun parse(
        rawCsv: String,
        defaultWeightUnit: WeightUnit = WeightUnit.KG,
        defaultLengthUnit: LengthUnit = LengthUnit.CM,
        nowEpochMillis: Long = DateTimeUtils.nowEpochMillis(),
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): CsvImportResult {
        val cleaned = rawCsv.removePrefix("\uFEFF")
        val lines = cleaned.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        if (lines.isEmpty()) return CsvImportResult(emptyList(), emptyList(), 0)

        var section = Section.GENERIC
        var weightUnit = defaultWeightUnit
        var lengthUnit = defaultLengthUnit
        val weights = mutableListOf<WeightEntry>()
        val measurements = mutableListOf<MeasurementEntry>()
        var skipped = 0

        for (line in lines) {
            val upper = line.uppercase()
            when {
                upper.startsWith("MASHLE -") ||
                    upper.startsWith("GERADO EM") ||
                    upper.startsWith("NOME;") || upper.startsWith("NOME,") ||
                    upper.startsWith("ALTURA") ||
                    upper.startsWith("META DE PESO") -> continue

                upper.startsWith("HISTORICO DE PESO") || upper.startsWith("HISTÓRICO DE PESO") -> {
                    section = Section.WEIGHTS
                    continue
                }

                upper.startsWith("HISTORICO DE MEDIDAS") || upper.startsWith("HISTÓRICO DE MEDIDAS") -> {
                    section = Section.MEASUREMENTS
                    if (upper.contains("(IN)")) lengthUnit = LengthUnit.IN
                    if (upper.contains("(CM)")) lengthUnit = LengthUnit.CM
                    continue
                }
            }

            val delimiter = detectDelimiter(line)
            val cols = splitCsvLine(line, delimiter)
            if (cols.size < 2) continue

            // Detecta linha de cabeçalho (ex.: "Data e hora;Peso (kg);Nota" ou "Data,Peso")
            val firstColLower = cols[0].lowercase()
            if (firstColLower.contains("data") || firstColLower.contains("date")) {
                val secondLower = cols.getOrElse(1) { "" }.lowercase()
                if (secondLower.contains("(lb)")) weightUnit = WeightUnit.LB
                if (secondLower.contains("(kg)")) weightUnit = WeightUnit.KG
                if (secondLower.contains("(in)")) lengthUnit = LengthUnit.IN
                if (secondLower.contains("(cm)")) lengthUnit = LengthUnit.CM
                if (section == Section.GENERIC && secondLower.contains("cintura")) {
                    section = Section.MEASUREMENTS
                } else if (section == Section.GENERIC) {
                    section = Section.WEIGHTS
                }
                continue
            }

            val epochMillis = parseFlexibleDateTime(cols[0], nowEpochMillis, timeZone)
            if (epochMillis == null) {
                skipped++
                continue
            }

            if (section == Section.MEASUREMENTS) {
                fun parseMeas(index: Int): Double? {
                    val raw = cols.getOrElse(index) { "" }.trim()
                    if (raw.isEmpty()) return null
                    val v = InputValidator.validateOptionalMeasurement(raw, lengthUnit, "medida")
                    return (v as? ValidationResult.Valid)?.value
                }

                val waist = parseMeas(1)
                val hip = parseMeas(2)
                val chest = parseMeas(3)
                val arm = parseMeas(4)
                val thigh = parseMeas(5)
                val neck = parseMeas(6)
                if (listOf(waist, hip, chest, arm, thigh, neck).any { it != null }) {
                    measurements.add(
                        MeasurementEntry(
                            id = 0L,
                            recordedAtEpochMillis = epochMillis,
                            waistCm = waist,
                            hipCm = hip,
                            chestCm = chest,
                            armCm = arm,
                            thighCm = thigh,
                            neckCm = neck
                        )
                    )
                } else {
                    skipped++
                }
            } else {
                val weightValidation = InputValidator.validateWeight(cols[1], weightUnit)
                if (weightValidation is ValidationResult.Valid) {
                    val note = cols.getOrElse(2) { "" }.trim().take(200).ifEmpty { null }
                    weights.add(
                        WeightEntry(
                            id = 0L,
                            weightKg = weightValidation.value,
                            recordedAtEpochMillis = epochMillis,
                            note = note
                        )
                    )
                } else {
                    skipped++
                }
            }
        }

        return CsvImportResult(
            weights = weights,
            measurements = measurements,
            skippedRows = skipped
        )
    }

    private fun detectDelimiter(line: String): Char {
        val semicolons = line.count { it == ';' }
        val commas = line.count { it == ',' }
        return if (semicolons >= commas && semicolons > 0) ';' else ','
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    /**
     * Aceita formatos:
     * - "DD/MM/AAAA às HH:MM" (padrão exportado pelo Mashle)
     * - "DD/MM/AAAA HH:MM" ou "DD/MM/AAAA"
     * - "AAAA-MM-DD HH:MM" ou "AAAA-MM-DD"
     */
    private fun parseFlexibleDateTime(
        raw: String,
        nowEpochMillis: Long,
        timeZone: TimeZone
    ): Long? {
        val trimmed = raw.trim()

        // 1. Padrão brasileiro: DD/MM/AAAA [às] [HH:MM]
        val brRegex = Regex("""^(\d{2})/(\d{2})/(\d{4})(?:\s+(?:às|as)?\s*(\d{2}):(\d{2}))?$""", RegexOption.IGNORE_CASE)
        brRegex.matchEntire(trimmed)?.let { m ->
            val day = m.groupValues[1].toIntOrNull() ?: return null
            val month = m.groupValues[2].toIntOrNull() ?: return null
            val year = m.groupValues[3].toIntOrNull() ?: return null
            val hour = m.groupValues[4].toIntOrNull() ?: 8
            val minute = m.groupValues[5].toIntOrNull() ?: 0
            return buildEpochMillis(year, month, day, hour, minute, nowEpochMillis, timeZone)
        }

        // 2. Padrão ISO: AAAA-MM-DD [T| ] [HH:MM]
        val isoRegex = Regex("""^(\d{4})-(\d{2})-(\d{2})(?:[T\s]+(\d{2}):(\d{2})(?::\d{2})?)?$""")
        isoRegex.matchEntire(trimmed)?.let { m ->
            val year = m.groupValues[1].toIntOrNull() ?: return null
            val month = m.groupValues[2].toIntOrNull() ?: return null
            val day = m.groupValues[3].toIntOrNull() ?: return null
            val hour = m.groupValues[4].toIntOrNull() ?: 8
            val minute = m.groupValues[5].toIntOrNull() ?: 0
            return buildEpochMillis(year, month, day, hour, minute, nowEpochMillis, timeZone)
        }

        return null
    }

    private fun buildEpochMillis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        nowEpochMillis: Long,
        timeZone: TimeZone
    ): Long? {
        if (year !in 2000..2100) return null
        val localDate = runCatching { LocalDate(year, month, day) }.getOrNull() ?: return null
        val localTime = runCatching { LocalTime(hour, minute) }.getOrNull() ?: return null
        val millis = LocalDateTime(localDate, localTime).toInstant(timeZone).toEpochMilliseconds()
        // Tolerância de 5 minutos para datas no futuro
        return if (millis <= nowEpochMillis + 5 * 60 * 1000L) millis else null
    }
}

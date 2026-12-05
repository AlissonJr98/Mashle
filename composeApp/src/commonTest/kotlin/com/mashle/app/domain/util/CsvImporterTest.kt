package com.mashle.app.domain.util

import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import kotlinx.datetime.TimeZone
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CsvImporterTest {

    @Test
    fun reimportaCsvGeradoPeloProprioMashleComPrecisao() {
        val tz = TimeZone.UTC
        val now = 1_780_000_000_000L
        val profile = UserProfile("Alisson", "1998-05-15", Sex.MALE, 178.0, 74.0)
        val originalWeights = listOf(
            WeightEntry(1, 78.5, 1_750_000_000_000L, "[Em jejum] Pós treino; bom dia"),
            WeightEntry(2, 79.2, 1_749_000_000_000L, null)
        )
        val originalMeasurements = listOf(
            MeasurementEntry(1, 1_750_000_000_000L, waistCm = 84.5, neckCm = 38.0)
        )

        val csv = ReportFormatter.buildCsv(
            profile = profile,
            weightsDesc = originalWeights,
            measurementsDesc = originalMeasurements,
            preferences = AppPreferences(weightUnit = WeightUnit.KG, lengthUnit = LengthUnit.CM),
            nowEpochMillis = now
        )

        val imported = CsvImporter.parse(csv, nowEpochMillis = now, timeZone = TimeZone.currentSystemDefault())
        assertEquals(2, imported.weights.size)
        assertEquals(1, imported.measurements.size)
        assertEquals(0, imported.skippedRows)
        assertTrue(abs(imported.weights[0].weightKg - 78.5) < 0.05)
        assertEquals("[Em jejum] Pós treino; bom dia", imported.weights[0].note)
        assertTrue(abs((imported.measurements[0].waistCm ?: 0.0) - 84.5) < 0.05)
        assertTrue(abs((imported.measurements[0].neckCm ?: 0.0) - 38.0) < 0.05)
        assertTrue(tz == TimeZone.UTC)
    }

    @Test
    fun importaCsvExternoGenericoEmIsoELibrasEIgnoraLinhasInvalidas() {
        val externalCsv = """
            Date,Weight (lb),Note
            2026-01-10,165.0,Planilha antiga
            2026-01-15 07:30,163.5,Em jejum
            linha_invalida,abc,erro
            2026-01-20,9999.0,absurdo
        """.trimIndent()

        val result = CsvImporter.parse(
            rawCsv = externalCsv,
            nowEpochMillis = 1_800_000_000_000L,
            timeZone = TimeZone.UTC
        )
        assertEquals(2, result.weights.size)
        assertEquals(2, result.skippedRows)
        // 165 lb ~= 74.84 kg
        assertTrue(result.weights[0].weightKg in 74.5..75.2)
        assertEquals("Planilha antiga", result.weights[0].note)
    }
}

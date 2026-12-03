package com.mashle.app.domain.util

import com.mashle.app.domain.model.AppPreferences
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import kotlin.test.Test
import kotlin.test.assertTrue

class ReportFormatterTest {

    @Test
    fun geraCsvComCabecalhoEValoresEscapados() {
        val profile = UserProfile(
            name = "Alisson",
            birthDateIso = "1998-05-15",
            sex = Sex.MALE,
            heightCm = 178.0,
            targetWeightKg = 74.0
        )
        val weights = listOf(
            WeightEntry(id = 1, weightKg = 78.5, recordedAtEpochMillis = 1_700_000_000_000L, note = "Jejum; pós treino")
        )
        val measurements = listOf(
            MeasurementEntry(id = 1, recordedAtEpochMillis = 1_700_000_000_000L, waistCm = 84.0, neckCm = 38.0)
        )

        val csv = ReportFormatter.buildCsv(
            profile = profile,
            weightsDesc = weights,
            measurementsDesc = measurements,
            preferences = AppPreferences(weightUnit = WeightUnit.KG, lengthUnit = LengthUnit.CM),
            nowEpochMillis = 1_700_000_000_000L
        )

        assertTrue(csv.startsWith("\uFEFFMASHLE - RELATORIO CORPORAL"))
        assertTrue(csv.contains("Nome;Alisson"))
        assertTrue(csv.contains("78,5;\"Jejum; pós treino\""))
        assertTrue(csv.contains("84,0;;;;;38,0"))
    }

    @Test
    fun geraDadosEstruturadosDePdfComDestaquesDeSaude() {
        val profile = UserProfile(
            name = "Alisson",
            birthDateIso = "1998-05-15",
            sex = Sex.MALE,
            heightCm = 178.0,
            targetWeightKg = 74.0
        )
        val now = 1_700_000_000_000L
        val weights = listOf(
            WeightEntry(id = 1, weightKg = 78.0, recordedAtEpochMillis = now)
        )
        val measurements = listOf(
            MeasurementEntry(id = 1, recordedAtEpochMillis = now, waistCm = 84.0, neckCm = 38.0)
        )

        val pdf = ReportFormatter.buildPdfReportData(
            profile = profile,
            weightsDesc = weights,
            measurementsDesc = measurements,
            preferences = AppPreferences(),
            nowEpochMillis = now
        )

        assertTrue(pdf.healthHighlightsLines.any { it.contains("IMC atual:") })
        assertTrue(pdf.healthHighlightsLines.any { it.contains("% Gordura est. (US Navy):") })
        assertTrue(pdf.healthHighlightsLines.any { it.contains("Relação Cintura-Altura:") })
        assertTrue(pdf.weightRows.size == 1)
        assertTrue(pdf.measurementRows.size == 1)
    }
}

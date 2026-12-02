package com.mashle.app.domain.util

import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightUnit
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UnitConverterTest {

    @Test
    fun converteKgParaLbEVoltaComPrecisao() {
        val kgOriginal = 75.5
        val emLb = UnitConverter.kgToLb(kgOriginal)
        assertTrue(abs(emLb - 166.449) < 0.01)

        val voltaKg = UnitConverter.lbToKg(emLb)
        assertTrue(abs(voltaKg - kgOriginal) < 0.0001)

        // Verifica helpers bidirecionais de exibição
        assertEquals(kgOriginal, UnitConverter.toDisplayWeight(kgOriginal, WeightUnit.KG))
        assertTrue(abs(UnitConverter.fromDisplayWeight(emLb, WeightUnit.LB) - kgOriginal) < 0.0001)
    }

    @Test
    fun converteCmParaPolegadasEVoltaComPrecisao() {
        val cmOriginal = 175.0
        val emIn = UnitConverter.cmToIn(cmOriginal)
        assertTrue(abs(emIn - 68.8976) < 0.01)

        val voltaCm = UnitConverter.inToCm(emIn)
        assertTrue(abs(voltaCm - cmOriginal) < 0.0001)

        // Verifica helpers bidirecionais de exibição
        assertEquals(cmOriginal, UnitConverter.toDisplayLength(cmOriginal, LengthUnit.CM))
        assertTrue(abs(UnitConverter.fromDisplayLength(emIn, LengthUnit.IN) - cmOriginal) < 0.0001)
    }

    @Test
    fun formataValoresDecimaisComVirgulaBrasileiraESeguranca() {
        assertEquals("72,5 kg", UnitConverter.formatWeight(72.5, WeightUnit.KG))
        assertEquals("175,0 cm", UnitConverter.formatLength(175.0, LengthUnit.CM))
        assertEquals("0,0", UnitConverter.formatDecimal(0.0, 1))
        assertEquals("-2,4", UnitConverter.formatDecimal(-2.36, 1))
        assertEquals("0", UnitConverter.formatDecimal(Double.NaN, 1))
        assertEquals("0", UnitConverter.formatDecimal(Double.POSITIVE_INFINITY, 1))
    }

    @Test
    fun detectaSeRegistroDeMedidasPossuiAlgumValor() {
        val vazio = MeasurementEntry(recordedAtEpochMillis = 1L)
        assertFalse(vazio.hasAnyMeasurement())

        val preenchido = MeasurementEntry(recordedAtEpochMillis = 1L, waistCm = 82.0)
        assertTrue(preenchido.hasAnyMeasurement())
    }
}

package com.mashle.app.domain.util

import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.WeightUnit
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Conversor oficial de unidades do Mashle.
 *
 * Regra de ouro do projeto: o banco de dados SEMPRE guarda peso em KG e comprimentos em CM.
 * Este conversor transforma os valores apenas na hora de exibir para o usuário ou receber a digitação.
 */
object UnitConverter {

    private const val LB_PER_KG = 2.20462262185
    private const val CM_PER_INCH = 2.54

    fun kgToLb(kg: Double): Double = kg * LB_PER_KG

    fun lbToKg(lb: Double): Double = lb / LB_PER_KG

    fun cmToIn(cm: Double): Double = cm / CM_PER_INCH

    fun inToCm(inches: Double): Double = inches * CM_PER_INCH

    fun toDisplayWeight(weightKg: Double, unit: WeightUnit): Double =
        when (unit) {
            WeightUnit.KG -> weightKg
            WeightUnit.LB -> kgToLb(weightKg)
        }

    fun fromDisplayWeight(value: Double, unit: WeightUnit): Double =
        when (unit) {
            WeightUnit.KG -> value
            WeightUnit.LB -> lbToKg(value)
        }

    fun toDisplayLength(lengthCm: Double, unit: LengthUnit): Double =
        when (unit) {
            LengthUnit.CM -> lengthCm
            LengthUnit.IN -> cmToIn(lengthCm)
        }

    fun fromDisplayLength(value: Double, unit: LengthUnit): Double =
        when (unit) {
            LengthUnit.CM -> value
            LengthUnit.IN -> inToCm(value)
        }

    /**
     * Formata um número decimal com separador brasileiro (",") de forma 100% multiplataforma
     * (sem depender de java.lang.String.format, funcionando igual no Android e no iOS).
     */
    fun formatDecimal(value: Double, decimals: Int = 1): String {
        if (!value.isFinite()) return "0"
        val safeDecimals = decimals.coerceIn(0, 4)
        val factor = 10.0.pow(safeDecimals)
        val scaled = (value * factor).roundToLong()
        val isNegative = scaled < 0L
        val absScaled = abs(scaled)
        val factorLong = factor.roundToLong()
        val integerPart = absScaled / factorLong
        val fractionPart = absScaled % factorLong
        val sign = if (isNegative) "-" else ""

        return if (safeDecimals == 0) {
            "$sign$integerPart"
        } else {
            val fractionStr = fractionPart.toString().padStart(safeDecimals, '0')
            "$sign$integerPart,$fractionStr"
        }
    }

    fun formatWeight(weightKg: Double, unit: WeightUnit): String =
        "${formatDecimal(toDisplayWeight(weightKg, unit), 1)} ${unit.symbol}"

    fun formatLength(lengthCm: Double, unit: LengthUnit): String =
        "${formatDecimal(toDisplayLength(lengthCm, unit), 1)} ${unit.symbol}"
}

package com.mashle.app.domain.util

import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.WeightUnit
import kotlinx.datetime.LocalDate
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InputValidatorTest {

    private val hoje = LocalDate(year = 2026, month = 12, day = 2)

    @Test
    fun aceitaVirgulaEPontoEmNumerosDecimais() {
        assertEquals(72.5, InputValidator.parseDecimal("72,5"))
        assertEquals(72.5, InputValidator.parseDecimal("72.5"))
        assertEquals(80.0, InputValidator.parseDecimal(" 80 "))
        assertNull(InputValidator.parseDecimal(""))
        assertNull(InputValidator.parseDecimal("72,5,1"))
        assertNull(InputValidator.parseDecimal("abc"))
        assertNull(InputValidator.parseDecimal("-10"))
    }

    @Test
    fun validaNomeComRegrasDeSeguranca() {
        assertIs<ValidationResult.Invalid>(InputValidator.validateName("   "))
        assertIs<ValidationResult.Invalid>(InputValidator.validateName("A"))

        val valid = assertIs<ValidationResult.Valid<String>>(InputValidator.validateName("  Alisson  "))
        assertEquals("Alisson", valid.value)
    }

    @Test
    fun validaDataDeNascimentoRejeitandoDatasFalsasEFuturas() {
        assertIs<ValidationResult.Invalid>(InputValidator.validateBirthDate("", hoje))
        assertIs<ValidationResult.Invalid>(InputValidator.validateBirthDate("31/02/1998", hoje))
        assertIs<ValidationResult.Invalid>(InputValidator.validateBirthDate("01/01/2030", hoje))
        assertIs<ValidationResult.Invalid>(InputValidator.validateBirthDate("01/01/2020", hoje))
        assertIs<ValidationResult.Invalid>(InputValidator.validateBirthDate("01/01/1800", hoje))

        val valid = assertIs<ValidationResult.Valid<String>>(
            InputValidator.validateBirthDate("15/05/1998", hoje)
        )
        assertEquals("1998-05-15", valid.value)
    }

    @Test
    fun validaAlturaEPesoRejeitandoValoresAbsurdos() {
        assertIs<ValidationResult.Invalid>(InputValidator.validateHeight("10", LengthUnit.CM))
        assertIs<ValidationResult.Invalid>(InputValidator.validateHeight("400", LengthUnit.CM))
        val validHeight = assertIs<ValidationResult.Valid<Double>>(
            InputValidator.validateHeight("175,5", LengthUnit.CM)
        )
        assertEquals(175.5, validHeight.value)

        assertIs<ValidationResult.Invalid>(InputValidator.validateWeight("5", WeightUnit.KG))
        assertIs<ValidationResult.Invalid>(InputValidator.validateWeight("999", WeightUnit.KG))
        val validLb = assertIs<ValidationResult.Valid<Double>>(
            InputValidator.validateWeight("154,3", WeightUnit.LB)
        )
        assertTrue(abs(validLb.value - 70.0) < 0.05)
    }

    @Test
    fun validaMedidaOpcionalPermitindoVazio() {
        val empty = assertIs<ValidationResult.Valid<Double?>>(
            InputValidator.validateOptionalMeasurement("", LengthUnit.CM, "Cintura")
        )
        assertNull(empty.value)

        assertIs<ValidationResult.Invalid>(
            InputValidator.validateOptionalMeasurement("5", LengthUnit.CM, "Cintura")
        )

        val valid = assertIs<ValidationResult.Valid<Double?>>(
            InputValidator.validateOptionalMeasurement("82,5", LengthUnit.CM, "Cintura")
        )
        assertEquals(82.5, valid.value)
    }

    @Test
    fun validaEmailESenhaParaAutenticacao() {
        assertIs<ValidationResult.Invalid>(InputValidator.validateEmail(""))
        assertIs<ValidationResult.Invalid>(InputValidator.validateEmail("invalido"))
        assertIs<ValidationResult.Invalid>(InputValidator.validateEmail("a@b"))
        val validEmail = assertIs<ValidationResult.Valid<String>>(
            InputValidator.validateEmail("  alisson@exemplo.com ")
        )
        assertEquals("alisson@exemplo.com", validEmail.value)

        assertIs<ValidationResult.Invalid>(InputValidator.validatePassword(""))
        assertIs<ValidationResult.Invalid>(InputValidator.validatePassword("12345"))
        assertIs<ValidationResult.Valid<String>>(InputValidator.validatePassword("123456"))

        assertIs<ValidationResult.Invalid>(InputValidator.validateConfirmPassword("123456", "654321"))
        assertIs<ValidationResult.Valid<Unit>>(InputValidator.validateConfirmPassword("123456", "123456"))
    }

    @Test
    fun validaUsernameSocial() {
        assertIs<ValidationResult.Invalid>(InputValidator.validateUsername(""))
        assertIs<ValidationResult.Invalid>(InputValidator.validateUsername("ab"))
        assertIs<ValidationResult.Invalid>(InputValidator.validateUsername("com espaco"))
        assertIs<ValidationResult.Invalid>(InputValidator.validateUsername("invalido!"))

        val valid = assertIs<ValidationResult.Valid<String>>(
            InputValidator.validateUsername("  @Alisson_98 ")
        )
        assertEquals("alisson_98", valid.value)
    }
}

package com.mashle.app.domain.util

import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.WeightUnit
import kotlinx.datetime.LocalDate

/**
 * Resultado padronizado de validação de entrada do usuário.
 */
sealed interface ValidationResult<out T> {
    data class Valid<T>(val value: T) : ValidationResult<T>
    data class Invalid(val errorMessage: String) : ValidationResult<Nothing>
}

/**
 * Validador central de entradas do usuário.
 *
 * SEGURANÇA E QUALIDADE:
 * - Impede valores vazios, letras em campos numéricos, NaN/Infinity e números absurdos.
 * - Aceita tanto vírgula (",") quanto ponto (".") como separador decimal.
 * - Retorna sempre mensagens amigáveis em português para nunca travar o aplicativo.
 */
object InputValidator {

    const val MIN_WEIGHT_KG = 20.0
    const val MAX_WEIGHT_KG = 400.0

    const val MIN_HEIGHT_CM = 50.0
    const val MAX_HEIGHT_CM = 260.0

    const val MIN_MEASUREMENT_CM = 10.0
    const val MAX_MEASUREMENT_CM = 300.0

    private const val MIN_AGE_YEARS = 10
    private const val MAX_AGE_YEARS = 120

    /**
     * Converte texto digitado pelo usuário em Double, aceitando vírgula ou ponto.
     * Retorna null se estiver vazio, mal formatado ou não for um número finito.
     */
    fun parseDecimal(raw: String): Double? {
        val cleaned = raw.trim().replace(',', '.')
        if (cleaned.isEmpty()) return null
        // Aceita somente dígitos opcionais + um único ponto decimal (evita "1.2.3", "NaN", "1e9")
        if (!Regex("""^\d+(\.\d+)?$""").matches(cleaned)) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        return if (parsed.isFinite()) parsed else null
    }

    fun validateName(raw: String): ValidationResult<String> {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult.Invalid("Informe seu nome.")
            trimmed.length < 2 -> ValidationResult.Invalid("O nome precisa ter pelo menos 2 letras.")
            trimmed.length > 60 -> ValidationResult.Invalid("Use um nome com até 60 caracteres.")
            else -> ValidationResult.Valid(trimmed)
        }
    }

    /**
     * Valida data de nascimento digitada no formato brasileiro DD/MM/AAAA
     * e devolve no formato ISO-8601 (AAAA-MM-DD) para guardar no banco.
     */
    fun validateBirthDate(raw: String, today: LocalDate): ValidationResult<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Invalid("Informe sua data de nascimento (DD/MM/AAAA).")
        }

        val match = Regex("""^(\d{2})/(\d{2})/(\d{4})$""").matchEntire(trimmed)
            ?: return ValidationResult.Invalid("Use o formato DD/MM/AAAA (ex.: 15/05/1998).")

        val day = match.groupValues[1].toIntOrNull()
            ?: return ValidationResult.Invalid("Dia inválido.")
        val month = match.groupValues[2].toIntOrNull()
            ?: return ValidationResult.Invalid("Mês inválido.")
        val year = match.groupValues[3].toIntOrNull()
            ?: return ValidationResult.Invalid("Ano inválido.")

        val date = runCatching { LocalDate(year = year, month = month, day = day) }.getOrNull()
            ?: return ValidationResult.Invalid("Esta data não existe no calendário.")

        if (date > today) {
            return ValidationResult.Invalid("A data de nascimento não pode estar no futuro.")
        }

        val age = calculateAgeYears(birthDate = date, today = today)
        if (age < MIN_AGE_YEARS) {
            return ValidationResult.Invalid("A idade mínima para uso é de $MIN_AGE_YEARS anos.")
        }
        if (age > MAX_AGE_YEARS) {
            return ValidationResult.Invalid("Verifique o ano informado — parece distante demais.")
        }

        return ValidationResult.Valid(date.toString())
    }

    /**
     * Valida altura na unidade atual e devolve o valor convertido em centímetros (cm).
     */
    fun validateHeight(raw: String, unit: LengthUnit): ValidationResult<Double> {
        val parsed = parseDecimal(raw)
            ?: return ValidationResult.Invalid("Informe uma altura válida em ${unit.symbol}.")

        val heightCm = UnitConverter.fromDisplayLength(parsed, unit)
        if (heightCm < MIN_HEIGHT_CM || heightCm > MAX_HEIGHT_CM) {
            val minDisp = UnitConverter.formatDecimal(UnitConverter.toDisplayLength(MIN_HEIGHT_CM, unit), 0)
            val maxDisp = UnitConverter.formatDecimal(UnitConverter.toDisplayLength(MAX_HEIGHT_CM, unit), 0)
            return ValidationResult.Invalid(
                "A altura deve ficar entre $minDisp e $maxDisp ${unit.symbol}."
            )
        }
        return ValidationResult.Valid(heightCm)
    }

    /**
     * Valida peso (atual ou meta) na unidade atual e devolve o valor convertido em quilogramas (kg).
     */
    fun validateWeight(
        raw: String,
        unit: WeightUnit,
        fieldLabel: String = "peso"
    ): ValidationResult<Double> {
        val parsed = parseDecimal(raw)
            ?: return ValidationResult.Invalid("Informe um $fieldLabel válido em ${unit.symbol}.")

        val weightKg = UnitConverter.fromDisplayWeight(parsed, unit)
        if (weightKg < MIN_WEIGHT_KG || weightKg > MAX_WEIGHT_KG) {
            val minDisp = UnitConverter.formatDecimal(UnitConverter.toDisplayWeight(MIN_WEIGHT_KG, unit), 0)
            val maxDisp = UnitConverter.formatDecimal(UnitConverter.toDisplayWeight(MAX_WEIGHT_KG, unit), 0)
            return ValidationResult.Invalid(
                "O $fieldLabel deve ficar entre $minDisp e $maxDisp ${unit.symbol}."
            )
        }
        return ValidationResult.Valid(weightKg)
    }

    /**
     * Valida uma medida corporal opcional (cintura, quadril, peito, braço, coxa, pescoço).
     * Se o campo estiver vazio, retorna Valid(null) porque cada medida é opcional individualmente.
     */
    fun validateOptionalMeasurement(
        raw: String,
        unit: LengthUnit,
        fieldLabel: String
    ): ValidationResult<Double?> {
        if (raw.trim().isEmpty()) return ValidationResult.Valid(null)
        val parsed = parseDecimal(raw)
            ?: return ValidationResult.Invalid("Valor inválido para $fieldLabel.")

        val cm = UnitConverter.fromDisplayLength(parsed, unit)
        if (cm < MIN_MEASUREMENT_CM || cm > MAX_MEASUREMENT_CM) {
            val minDisp = UnitConverter.formatDecimal(UnitConverter.toDisplayLength(MIN_MEASUREMENT_CM, unit), 0)
            val maxDisp = UnitConverter.formatDecimal(UnitConverter.toDisplayLength(MAX_MEASUREMENT_CM, unit), 0)
            return ValidationResult.Invalid(
                "$fieldLabel deve ficar entre $minDisp e $maxDisp ${unit.symbol}."
            )
        }
        return ValidationResult.Valid(cm)
    }

    fun validateEmail(raw: String): ValidationResult<String> {
        val trimmed = raw.trim()
        val emailRegex = Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")
        return when {
            trimmed.isEmpty() -> ValidationResult.Invalid("Informe seu e-mail.")
            trimmed.length > 120 -> ValidationResult.Invalid("E-mail muito longo.")
            !emailRegex.matches(trimmed) -> ValidationResult.Invalid("Digite um e-mail válido (ex.: nome@email.com).")
            else -> ValidationResult.Valid(trimmed)
        }
    }

    fun validatePassword(raw: String): ValidationResult<String> = when {
        raw.isEmpty() -> ValidationResult.Invalid("Informe sua senha.")
        raw.length < 6 -> ValidationResult.Invalid("A senha precisa ter pelo menos 6 caracteres.")
        raw.length > 128 -> ValidationResult.Invalid("Senha muito longa.")
        else -> ValidationResult.Valid(raw)
    }

    fun validateConfirmPassword(password: String, confirm: String): ValidationResult<Unit> = when {
        confirm.isEmpty() -> ValidationResult.Invalid("Confirme sua senha.")
        confirm != password -> ValidationResult.Invalid("As senhas não conferem.")
        else -> ValidationResult.Valid(Unit)
    }

    fun validateUsername(raw: String): ValidationResult<String> {
        val cleaned = raw.trim().removePrefix("@").lowercase()
        return when {
            cleaned.isEmpty() -> ValidationResult.Invalid("Escolha um @usuario.")
            cleaned.length < 3 -> ValidationResult.Invalid("Use pelo menos 3 caracteres.")
            cleaned.length > 20 -> ValidationResult.Invalid("Use no máximo 20 caracteres.")
            !Regex("""^[a-z0-9_]{3,20}$""").matches(cleaned) ->
                ValidationResult.Invalid("Use apenas letras minúsculas, números e _ (sem espaços).")
            else -> ValidationResult.Valid(cleaned)
        }
    }

    fun formatIsoDateToBr(isoDate: String): String {
        val parts = isoDate.split("-")
        return if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else isoDate
    }

    private fun calculateAgeYears(birthDate: LocalDate, today: LocalDate): Int {
        var years = today.year - birthDate.year
        val birthdayPassed =
            today.month > birthDate.month ||
                (today.month == birthDate.month && today.day >= birthDate.day)
        if (!birthdayPassed) {
            years -= 1
        }
        return years
    }
}

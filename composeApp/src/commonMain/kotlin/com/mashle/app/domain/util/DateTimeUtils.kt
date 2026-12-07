package com.mashle.app.domain.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Utilitários multiplataforma de data e hora usando kotlinx-datetime.
 *
 * Todas as datas são gravadas no banco como epochMillis (UTC) e exibidas
 * no fuso horário atual do aparelho em formato brasileiro (DD/MM/AAAA e HH:MM).
 */
object DateTimeUtils {

    fun nowEpochMillis(): Long = Clock.System.now().toEpochMilliseconds()

    fun formatDateBr(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): String {
        val local = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone)
        val day = local.day.toString().padStart(2, '0')
        val month = local.monthNumberCompat().toString().padStart(2, '0')
        val year = local.year.toString().padStart(4, '0')
        return "$day/$month/$year"
    }

    fun formatDateIso(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): String {
        val local = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone)
        val year = local.year.toString().padStart(4, '0')
        val month = local.monthNumberCompat().toString().padStart(2, '0')
        val day = local.day.toString().padStart(2, '0')
        return "$year-$month-$day"
    }

    fun todayIso(
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): String = formatDateIso(nowEpochMillis(), timeZone)

    fun formatShortDateBr(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): String {
        val local = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone)
        val day = local.day.toString().padStart(2, '0')
        val month = local.monthNumberCompat().toString().padStart(2, '0')
        return "$day/$month"
    }

    fun formatTimeBr(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): String {
        val local = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(timeZone)
        val hour = local.hour.toString().padStart(2, '0')
        val minute = local.minute.toString().padStart(2, '0')
        return "$hour:$minute"
    }

    fun formatDateTimeBr(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): String = "${formatDateBr(epochMillis, timeZone)} às ${formatTimeBr(epochMillis, timeZone)}"

    /**
     * Valida data (DD/MM/AAAA) e hora (HH:MM) e converte para epochMillis UTC.
     * Rejeita datas inexistentes, horários fora de 00:00..23:59 e registros no futuro.
     */
    fun parseDateTimeBr(
        dateBr: String,
        timeBr: String,
        nowEpochMillis: Long = nowEpochMillis(),
        timeZone: TimeZone = TimeZone.currentSystemDefault()
    ): ValidationResult<Long> {
        val dateMatch = Regex("""^(\d{2})/(\d{2})/(\d{4})$""").matchEntire(dateBr.trim())
            ?: return ValidationResult.Invalid("Use a data no formato DD/MM/AAAA.")

        val timeMatch = Regex("""^(\d{2}):(\d{2})$""").matchEntire(timeBr.trim())
            ?: return ValidationResult.Invalid("Use a hora no formato HH:MM.")

        val day = dateMatch.groupValues[1].toIntOrNull()
            ?: return ValidationResult.Invalid("Dia inválido.")
        val month = dateMatch.groupValues[2].toIntOrNull()
            ?: return ValidationResult.Invalid("Mês inválido.")
        val year = dateMatch.groupValues[3].toIntOrNull()
            ?: return ValidationResult.Invalid("Ano inválido.")

        val hour = timeMatch.groupValues[1].toIntOrNull()
            ?: return ValidationResult.Invalid("Hora inválida.")
        val minute = timeMatch.groupValues[2].toIntOrNull()
            ?: return ValidationResult.Invalid("Minuto inválido.")

        if (year < 2000 || year > 2100) {
            return ValidationResult.Invalid("Informe um ano entre 2000 e 2100.")
        }

        val localDate = runCatching { LocalDate(year = year, month = month, day = day) }.getOrNull()
            ?: return ValidationResult.Invalid("Esta data não existe no calendário.")

        val localTime = runCatching { LocalTime(hour = hour, minute = minute) }.getOrNull()
            ?: return ValidationResult.Invalid("Horário inválido (use de 00:00 até 23:59).")

        val epochMillis = LocalDateTime(localDate, localTime).toInstant(timeZone).toEpochMilliseconds()

        // Tolerância de 5 minutos para pequenas diferenças de segundos ao abrir o formulário
        val maxAllowedMillis = nowEpochMillis + 5 * 60 * 1000L
        if (epochMillis > maxAllowedMillis) {
            return ValidationResult.Invalid("A data/hora do registro não pode estar no futuro.")
        }

        return ValidationResult.Valid(epochMillis)
    }

    /** Formata digitação de data DD/MM/AAAA sem atrapalhar backspace. */
    fun formatDateTyping(previous: String, incoming: String): String {
        val isDeleting = incoming.length < previous.length
        val digits = incoming.filter { it.isDigit() }.take(8)
        if (isDeleting && previous.endsWith("/") && incoming == previous.dropLast(1)) {
            return digits
        }
        return buildString {
            digits.forEachIndexed { index, ch ->
                append(ch)
                if ((index == 1 || index == 3) && index != digits.lastIndex) {
                    append('/')
                }
            }
        }
    }

    /** Formata digitação de hora HH:MM sem atrapalhar backspace. */
    fun formatTimeTyping(previous: String, incoming: String): String {
        val isDeleting = incoming.length < previous.length
        val digits = incoming.filter { it.isDigit() }.take(4)
        if (isDeleting && previous.endsWith(":") && incoming == previous.dropLast(1)) {
            return digits
        }
        return buildString {
            digits.forEachIndexed { index, ch ->
                append(ch)
                if (index == 1 && index != digits.lastIndex) {
                    append(':')
                }
            }
        }
    }

    private fun LocalDateTime.monthNumberCompat(): Int = month.ordinal + 1
}

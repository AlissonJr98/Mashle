package com.mashle.app.domain.util

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DateTimeUtilsTest {

    private val utc = TimeZone.UTC
    // 02/12/2026 às 12:00 UTC em milissegundos
    private val agoraFixo = 1796212800000L

    @Test
    fun converteEFormataDataEHoraCorretamente() {
        val parsed = assertIs<ValidationResult.Valid<Long>>(
            DateTimeUtils.parseDateTimeBr(
                dateBr = "01/12/2026",
                timeBr = "08:30",
                nowEpochMillis = agoraFixo,
                timeZone = utc
            )
        )

        assertEquals("01/12/2026", DateTimeUtils.formatDateBr(parsed.value, utc))
        assertEquals("08:30", DateTimeUtils.formatTimeBr(parsed.value, utc))
        assertEquals("01/12/2026 às 08:30", DateTimeUtils.formatDateTimeBr(parsed.value, utc))
    }

    @Test
    fun rejeitaDatasInexistentesHorariosInvalidosEFuturo() {
        assertIs<ValidationResult.Invalid>(
            DateTimeUtils.parseDateTimeBr("31/02/2026", "10:00", agoraFixo, utc)
        )
        assertIs<ValidationResult.Invalid>(
            DateTimeUtils.parseDateTimeBr("01/12/2026", "25:99", agoraFixo, utc)
        )
        assertIs<ValidationResult.Invalid>(
            DateTimeUtils.parseDateTimeBr("03/12/2026", "10:00", agoraFixo, utc)
        )
        assertIs<ValidationResult.Invalid>(
            DateTimeUtils.parseDateTimeBr("", "10:00", agoraFixo, utc)
        )
    }
}

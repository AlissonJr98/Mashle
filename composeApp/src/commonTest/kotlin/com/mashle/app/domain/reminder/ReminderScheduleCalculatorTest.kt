package com.mashle.app.domain.reminder

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReminderScheduleCalculatorTest {

    @Test
    fun formataResumoDeDiasEHorarios() {
        assertEquals(
            "Todos os dias às 08:00",
            ReminderScheduleCalculator.formatSummary(8, 0, setOf(1, 2, 3, 4, 5, 6, 7))
        )
        assertEquals(
            "Seg a Sex às 07:30",
            ReminderScheduleCalculator.formatSummary(7, 30, setOf(2, 3, 4, 5, 6))
        )
        assertEquals(
            "Fins de semana às 09:15",
            ReminderScheduleCalculator.formatSummary(9, 15, setOf(1, 7))
        )
        assertEquals(
            "Seg, Qua, Sex às 19:05",
            ReminderScheduleCalculator.formatSummary(19, 5, setOf(2, 4, 6))
        )
    }

    @Test
    fun calculaProximoDiaDeDisparoCorretamente() {
        // Segunda (2), horário ainda hoje, segunda selecionada -> 0 dias
        assertEquals(
            0,
            ReminderScheduleCalculator.daysUntilNextTrigger(
                currentDayOfWeek = 2,
                isTodayTimeStillAhead = true,
                selectedDaysOfWeek = setOf(2, 4, 6)
            )
        )
        // Segunda (2), horário de hoje já passou, próxima quarta (4) -> 2 dias
        assertEquals(
            2,
            ReminderScheduleCalculator.daysUntilNextTrigger(
                currentDayOfWeek = 2,
                isTodayTimeStillAhead = false,
                selectedDaysOfWeek = setOf(2, 4, 6)
            )
        )
        // Sábado (7), só domingo (1) selecionado -> 1 dia
        assertEquals(
            1,
            ReminderScheduleCalculator.daysUntilNextTrigger(
                currentDayOfWeek = 7,
                isTodayTimeStillAhead = false,
                selectedDaysOfWeek = setOf(1)
            )
        )
        // Domingo (1), só domingo selecionado, horário já passou -> 7 dias
        assertEquals(
            7,
            ReminderScheduleCalculator.daysUntilNextTrigger(
                currentDayOfWeek = 1,
                isTodayTimeStillAhead = false,
                selectedDaysOfWeek = setOf(1)
            )
        )
    }

    @Test
    fun pulaLembreteInteligenteQuandoJaRegistrouPesoHoje() {
        assertTrue(
            ReminderScheduleCalculator.shouldSkipReminderForToday(
                skipIfLoggedToday = true,
                lastWeightLoggedDateIso = "2026-12-07",
                todayIso = "2026-12-07"
            )
        )
        assertFalse(
            ReminderScheduleCalculator.shouldSkipReminderForToday(
                skipIfLoggedToday = true,
                lastWeightLoggedDateIso = "2026-12-06",
                todayIso = "2026-12-07"
            )
        )
        assertFalse(
            ReminderScheduleCalculator.shouldSkipReminderForToday(
                skipIfLoggedToday = false,
                lastWeightLoggedDateIso = "2026-12-07",
                todayIso = "2026-12-07"
            )
        )
    }
}

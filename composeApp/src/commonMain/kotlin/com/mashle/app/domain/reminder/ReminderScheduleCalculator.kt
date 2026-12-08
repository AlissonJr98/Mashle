package com.mashle.app.domain.reminder

/**
 * Utilitário puro KMP para formatação e cálculo de dias dos lembretes locais.
 * Padrão dos dias da semana: 1=Dom, 2=Seg, 3=Ter, 4=Qua, 5=Qui, 6=Sex, 7=Sáb (compatível com Calendar).
 */
object ReminderScheduleCalculator {

    val WEEKDAYS_ORDERED: List<Pair<Int, String>> = listOf(
        1 to "Dom",
        2 to "Seg",
        3 to "Ter",
        4 to "Qua",
        5 to "Qui",
        6 to "Sex",
        7 to "Sáb"
    )

    fun formatTime(hour: Int, minute: Int): String {
        val h = hour.coerceIn(0, 23).toString().padStart(2, '0')
        val m = minute.coerceIn(0, 59).toString().padStart(2, '0')
        return "$h:$m"
    }

    fun formatSummary(hour: Int, minute: Int, daysOfWeek: Set<Int>): String {
        val validDays = daysOfWeek.filter { it in 1..7 }.toSet()
        val time = formatTime(hour, minute)
        val daysText = when {
            validDays.size == 7 -> "Todos os dias"
            validDays == setOf(2, 3, 4, 5, 6) -> "Seg a Sex"
            validDays == setOf(1, 7) -> "Fins de semana"
            validDays.isEmpty() -> "Todos os dias"
            else -> WEEKDAYS_ORDERED
                .filter { (day, _) -> day in validDays }
                .joinToString(", ") { (_, label) -> label }
        }
        return "$daysText às $time"
    }

    /**
     * Calcula quantos dias (0..7) avançar a partir de [currentDayOfWeek] (1..7)
     * para alcançar o próximo disparo válido, considerando se o horário de hoje já passou.
     */
    fun daysUntilNextTrigger(
        currentDayOfWeek: Int,
        isTodayTimeStillAhead: Boolean,
        selectedDaysOfWeek: Set<Int>
    ): Int {
        val validDays = selectedDaysOfWeek.filter { it in 1..7 }.toSet().ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }
        val startOffset = if (isTodayTimeStillAhead) 0 else 1
        for (offset in startOffset..7) {
            val candidateDay = ((currentDayOfWeek - 1 + offset) % 7) + 1
            if (candidateDay in validDays) return offset
        }
        return 1
    }

    /**
     * Lembrete inteligente: retorna true se o aviso de hoje deve ser pulado
     * porque o usuário já registrou seu peso nesta mesma data ISO (AAAA-MM-DD).
     */
    fun shouldSkipReminderForToday(
        skipIfLoggedToday: Boolean,
        lastWeightLoggedDateIso: String,
        todayIso: String
    ): Boolean {
        if (!skipIfLoggedToday) return false
        if (todayIso.length != 10 || lastWeightLoggedDateIso.length != 10) return false
        return lastWeightLoggedDateIso == todayIso
    }
}

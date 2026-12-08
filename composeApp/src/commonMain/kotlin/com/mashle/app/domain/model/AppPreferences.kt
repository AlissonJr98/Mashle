package com.mashle.app.domain.model

/**
 * Preferências simples e NÃO SENSÍVEIS do aplicativo.
 *
 * SEGURANÇA: nunca guardamos nome, peso, medidas ou data de nascimento aqui —
 * esses dados pessoais ficam exclusivamente no banco SQLDelight criptografado (SQLCipher).
 */
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val onboardingCompleted: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val discreteModeEnabled: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    /** Dias da semana ativos no padrão 1=Dom .. 7=Sáb. */
    val reminderDaysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    /** Lembrete inteligente: pula o aviso se o usuário já registrou o peso no dia. */
    val reminderSkipIfLoggedToday: Boolean = true,
    /** Última data ISO (AAAA-MM-DD) com registro de peso salvo (usada pelo lembrete inteligente). */
    val lastWeightLoggedDateIso: String = "",
    /** IDs de conquistas já celebradas (evita repetir o confete para conquistas antigas). */
    val seenAchievementIds: Set<String> = emptySet(),
    val seenAchievementsInitialized: Boolean = false,
    /** Hidratação diária local (data no formato DD/MM/AAAA + volume em ml). */
    val waterIntakeDateBr: String = "",
    val waterIntakeMl: Int = 0,
    /** Nível de atividade física semanal usado no cálculo local de TMB/TDEE e proteína. */
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    /** Datas ISO (AAAA-MM-DD) em que o usuário marcou check-in de treino ("Treinei hoje"). */
    val workoutDatesIso: Set<String> = emptySet(),
    /** Datas ISO (AAAA-MM-DD) em que o usuário bateu a meta diária de hidratação. */
    val hydrationGoalDatesIso: Set<String> = emptySet()
)

package com.mashle.app.domain.model

/**
 * Conquistas (Badges) desbloqueadas automaticamente pelo progresso do usuário.
 */
enum class AchievementId(
    val titlePtBr: String,
    val descriptionPtBr: String,
    val badgeEmoji: String
) {
    FIRST_WEIGHT(
        titlePtBr = "Primeiro Passo",
        descriptionPtBr = "Registrou seu primeiro peso",
        badgeEmoji = "🌱"
    ),
    WEIGHTS_5(
        titlePtBr = "Ritmo Constante",
        descriptionPtBr = "Completou 5 registros de peso",
        badgeEmoji = "📈"
    ),
    WEIGHTS_15(
        titlePtBr = "Disciplina de Ferro",
        descriptionPtBr = "Completou 15 registros de peso",
        badgeEmoji = "💪"
    ),
    STREAK_3(
        titlePtBr = "3 Dias Seguidos",
        descriptionPtBr = "Manteve registros por 3 dias consecutivos",
        badgeEmoji = "🔥"
    ),
    STREAK_7(
        titlePtBr = "Semana Invicta",
        descriptionPtBr = "Manteve registros por 7 dias consecutivos",
        badgeEmoji = "⚡"
    ),
    STREAK_30(
        titlePtBr = "Mês Lendário",
        descriptionPtBr = "Manteve registros por 30 dias consecutivos",
        badgeEmoji = "👑"
    ),
    FIRST_MEASUREMENT(
        titlePtBr = "Fita Métrica",
        descriptionPtBr = "Registrou suas primeiras medidas corporais",
        badgeEmoji = "📏"
    ),
    MEASUREMENTS_5(
        titlePtBr = "Evolução Detalhada",
        descriptionPtBr = "Completou 5 registros de medidas",
        badgeEmoji = "🎯"
    ),
    GOAL_25(
        titlePtBr = "25% da Meta",
        descriptionPtBr = "Alcançou um quarto do caminho até a meta",
        badgeEmoji = "🥉"
    ),
    GOAL_50(
        titlePtBr = "Metade do Caminho",
        descriptionPtBr = "Chegou a 50% da meta de peso",
        badgeEmoji = "🥈"
    ),
    GOAL_75(
        titlePtBr = "Reta Final",
        descriptionPtBr = "Chegou a 75% da meta de peso",
        badgeEmoji = "🥇"
    ),
    GOAL_100(
        titlePtBr = "Meta Atingida!",
        descriptionPtBr = "Conquistou sua meta de peso!",
        badgeEmoji = "🏆"
    )
}

data class AchievementStatus(
    val id: AchievementId,
    val unlocked: Boolean
)

data class AchievementSummary(
    val items: List<AchievementStatus>,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val goalProgressPercent: Int?,
    val totalWeightDeltaKg: Double?,
    val latestWeightKg: Double?
) {
    val unlockedIds: List<String> get() = items.filter { it.unlocked }.map { it.id.name }
    val unlockedCount: Int get() = items.count { it.unlocked }
}

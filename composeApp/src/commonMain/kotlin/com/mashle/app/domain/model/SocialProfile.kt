package com.mashle.app.domain.model

/**
 * Controles de privacidade do perfil social:
 * o usuário escolhe exatamente o que os amigos podem ou não ver.
 * Por segurança, peso exato e variação vêm DESLIGADOS por padrão.
 */
data class SocialPrivacySettings(
    val shareAchievements: Boolean = true,
    val shareProgressPercent: Boolean = true,
    val shareWeightDelta: Boolean = false,
    val shareCurrentWeight: Boolean = false,
    val discoverableByUsername: Boolean = true
)

/**
 * Perfil social do usuário compartilhado apenas conforme suas escolhas de privacidade.
 */
data class SocialProfile(
    val uid: String,
    val username: String,
    val displayName: String,
    val bio: String = "",
    val avatarColorIndex: Int = 0,
    val privacy: SocialPrivacySettings = SocialPrivacySettings(),
    val unlockedAchievementIds: List<String> = emptyList(),
    val currentStreakDays: Int = 0,
    val goalProgressPercent: Int? = null,
    val weightDeltaKg: Double? = null,
    val currentWeightKg: Double? = null
)

sealed interface SocialProfileSaveResult {
    data class Success(val profile: SocialProfile) : SocialProfileSaveResult
    data class Error(val message: String) : SocialProfileSaveResult
}

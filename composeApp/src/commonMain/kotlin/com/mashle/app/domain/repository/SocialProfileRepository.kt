package com.mashle.app.domain.repository

import com.mashle.app.domain.model.AchievementSummary
import com.mashle.app.domain.model.SocialPrivacySettings
import com.mashle.app.domain.model.SocialProfile
import com.mashle.app.domain.model.SocialProfileSaveResult
import kotlinx.coroutines.flow.Flow

/**
 * Contrato multiplataforma para gerenciar o perfil social (@usuario, bio, avatar,
 * controles de privacidade e sincronização automática das conquistas).
 */
interface SocialProfileRepository {
    fun observeMySocialProfile(): Flow<SocialProfile?>
    suspend fun getMySocialProfile(): SocialProfile?
    suspend fun saveProfileDetails(
        username: String,
        displayName: String,
        bio: String,
        avatarColorIndex: Int,
        privacy: SocialPrivacySettings,
        achievementSummary: AchievementSummary
    ): SocialProfileSaveResult

    suspend fun updatePrivacy(
        privacy: SocialPrivacySettings,
        achievementSummary: AchievementSummary
    ): SocialProfileSaveResult

    /** Atualiza conquistas/progresso no documento social respeitando as escolhas de privacidade. */
    suspend fun syncAchievementsToCloud(achievementSummary: AchievementSummary)

    suspend fun deleteMySocialProfile()
}

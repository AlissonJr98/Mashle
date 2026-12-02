package com.mashle.app.data.repository

import com.mashle.app.domain.model.AchievementSummary
import com.mashle.app.domain.model.SocialPrivacySettings
import com.mashle.app.domain.model.SocialProfile
import com.mashle.app.domain.model.SocialProfileSaveResult
import com.mashle.app.domain.repository.SocialProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Implementação base para iOS (será conectada ao Firebase iOS SDK no futuro).
 */
class IosSocialProfileRepository : SocialProfileRepository {
    override fun observeMySocialProfile(): Flow<SocialProfile?> = MutableStateFlow(null)
    override suspend fun getMySocialProfile(): SocialProfile? = null
    override suspend fun saveProfileDetails(
        username: String,
        displayName: String,
        bio: String,
        avatarColorIndex: Int,
        privacy: SocialPrivacySettings,
        achievementSummary: AchievementSummary
    ): SocialProfileSaveResult = SocialProfileSaveResult.Error("Perfil social iOS pendente de configuração.")

    override suspend fun updatePrivacy(
        privacy: SocialPrivacySettings,
        achievementSummary: AchievementSummary
    ): SocialProfileSaveResult = SocialProfileSaveResult.Error("Perfil social iOS pendente de configuração.")

    override suspend fun syncAchievementsToCloud(achievementSummary: AchievementSummary) = Unit
    override suspend fun deleteMySocialProfile() = Unit
}

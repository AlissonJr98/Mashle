package com.mashle.app.data.repository

import com.mashle.app.domain.model.AchievementCheer
import com.mashle.app.domain.model.FriendActionResult
import com.mashle.app.domain.model.FriendRelation
import com.mashle.app.domain.model.SocialProfile
import com.mashle.app.domain.repository.FriendsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Implementação base para iOS (será conectada ao Firebase iOS SDK no futuro).
 */
class IosFriendsRepository : FriendsRepository {
    override fun observeFriendRelations(): Flow<List<FriendRelation>> = MutableStateFlow(emptyList())
    override fun observeCheersForFriend(targetUid: String): Flow<List<AchievementCheer>> =
        MutableStateFlow(emptyList())

    override suspend fun findUserByUsername(rawUsername: String): SocialProfile? = null
    override suspend fun sendFriendRequest(targetUid: String): FriendActionResult =
        FriendActionResult.Error("Amigos iOS pendente de configuração.")

    override suspend fun acceptFriendRequest(pairId: String): FriendActionResult =
        FriendActionResult.Error("Amigos iOS pendente de configuração.")

    override suspend fun removeOrDeclineFriendship(pairId: String): FriendActionResult =
        FriendActionResult.Error("Amigos iOS pendente de configuração.")

    override suspend fun toggleCheer(
        targetUid: String,
        achievementId: String,
        emoji: String
    ): FriendActionResult = FriendActionResult.Error("Reações iOS pendente de configuração.")

    override suspend fun clearAllMyFriendships() = Unit
}

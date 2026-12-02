package com.mashle.app.domain.repository

import com.mashle.app.domain.model.AchievementCheer
import com.mashle.app.domain.model.FriendActionResult
import com.mashle.app.domain.model.FriendRelation
import com.mashle.app.domain.model.SocialProfile
import kotlinx.coroutines.flow.Flow

/**
 * Contrato multiplataforma para gerenciamento de amigos, convites e reações em conquistas.
 */
interface FriendsRepository {
    fun observeFriendRelations(): Flow<List<FriendRelation>>
    fun observeCheersForFriend(targetUid: String): Flow<List<AchievementCheer>>
    suspend fun findUserByUsername(rawUsername: String): SocialProfile?
    suspend fun sendFriendRequest(targetUid: String): FriendActionResult
    suspend fun acceptFriendRequest(pairId: String): FriendActionResult
    suspend fun removeOrDeclineFriendship(pairId: String): FriendActionResult
    suspend fun toggleCheer(
        targetUid: String,
        achievementId: String,
        emoji: String
    ): FriendActionResult
    suspend fun clearAllMyFriendships()
}

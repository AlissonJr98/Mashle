package com.mashle.app.domain.model

/**
 * Status de uma relação de amizade entre dois usuários.
 */
enum class FriendshipStatus {
    PENDING,
    ACCEPTED
}

/**
 * Representa um amigo aceito ou um convite pendente (recebido ou enviado).
 */
data class FriendRelation(
    val pairId: String,
    val friendUid: String,
    val friendProfile: SocialProfile?,
    val status: FriendshipStatus,
    val isIncomingRequest: Boolean,
    val updatedAtEpochMillis: Long
)

/**
 * Reação positiva (👏, 🔥 ou 💪) de um amigo em uma conquista desbloqueada.
 */
data class AchievementCheer(
    val id: String,
    val targetUid: String,
    val senderUid: String,
    val senderName: String,
    val achievementId: String,
    val emoji: String,
    val createdAtEpochMillis: Long
)

/**
 * Posição no Desafio de Constância entre amigos (focado apenas em sequência e conquistas,
 * sem nunca expor peso corporal).
 */
data class ConsistencyRankEntry(
    val uid: String,
    val displayName: String,
    val username: String?,
    val avatarColorIndex: Int,
    val streakDays: Int,
    val unlockedAchievementsCount: Int,
    val isCurrentUser: Boolean,
    val rank: Int
)

sealed interface FriendActionResult {
    data class Success(val message: String) : FriendActionResult
    data class Error(val message: String) : FriendActionResult
}

/**
 * Utilitários puros e testáveis para amizades, reações e ranking de constância.
 */
object FriendshipUtils {
    val ALLOWED_CHEER_EMOJIS = listOf("👏", "🔥", "💪")

    fun pairId(uidA: String, uidB: String): String =
        if (uidA < uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"

    fun sortedParticipants(uidA: String, uidB: String): List<String> =
        if (uidA < uidB) listOf(uidA, uidB) else listOf(uidB, uidA)

    fun cheerId(senderUid: String, achievementId: String): String =
        "${senderUid}_${achievementId}"

    /**
     * Monta o ranking de constância ordenando por maior sequência de dias,
     * desempate por total de conquistas desbloqueadas e ordem alfabética.
     */
    fun buildConsistencyRanking(
        myUid: String,
        myDisplayName: String,
        myUsername: String?,
        myAvatarColorIndex: Int,
        myStreakDays: Int,
        myUnlockedCount: Int,
        acceptedFriends: List<FriendRelation>
    ): List<ConsistencyRankEntry> {
        val raw = buildList {
            if (myUid.isNotBlank()) {
                add(
                    ConsistencyRankEntry(
                        uid = myUid,
                        displayName = myDisplayName.ifBlank { "Você" },
                        username = myUsername,
                        avatarColorIndex = myAvatarColorIndex,
                        streakDays = myStreakDays.coerceAtLeast(0),
                        unlockedAchievementsCount = myUnlockedCount.coerceAtLeast(0),
                        isCurrentUser = true,
                        rank = 0
                    )
                )
            }

            acceptedFriends.forEach { rel ->
                val p = rel.friendProfile ?: return@forEach
                add(
                    ConsistencyRankEntry(
                        uid = rel.friendUid,
                        displayName = p.displayName,
                        username = p.username,
                        avatarColorIndex = p.avatarColorIndex,
                        streakDays = p.currentStreakDays.coerceAtLeast(0),
                        unlockedAchievementsCount = p.unlockedAchievementIds.size,
                        isCurrentUser = false,
                        rank = 0
                    )
                )
            }
        }

        return raw
            .sortedWith(
                compareByDescending<ConsistencyRankEntry> { it.streakDays }
                    .thenByDescending { it.unlockedAchievementsCount }
                    .thenBy { it.displayName.lowercase() }
            )
            .mapIndexed { index, entry -> entry.copy(rank = index + 1) }
    }
}

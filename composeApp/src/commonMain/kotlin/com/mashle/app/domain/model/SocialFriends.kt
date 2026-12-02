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

sealed interface FriendActionResult {
    data class Success(val message: String) : FriendActionResult
    data class Error(val message: String) : FriendActionResult
}

/**
 * Gera um ID determinístico e ordenado para o par de amigos (evita convites duplicados).
 */
object FriendshipUtils {
    val ALLOWED_CHEER_EMOJIS = listOf("👏", "🔥", "💪")

    fun pairId(uidA: String, uidB: String): String =
        if (uidA < uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"

    fun sortedParticipants(uidA: String, uidB: String): List<String> =
        if (uidA < uidB) listOf(uidA, uidB) else listOf(uidB, uidA)

    fun cheerId(senderUid: String, achievementId: String): String =
        "${senderUid}_${achievementId}"
}

package com.mashle.app.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.firestore
import com.mashle.app.domain.model.AchievementCheer
import com.mashle.app.domain.model.FriendActionResult
import com.mashle.app.domain.model.FriendRelation
import com.mashle.app.domain.model.FriendshipStatus
import com.mashle.app.domain.model.FriendshipUtils
import com.mashle.app.domain.model.SocialPrivacySettings
import com.mashle.app.domain.model.SocialProfile
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.FriendsRepository
import com.mashle.app.domain.repository.SocialProfileRepository
import com.mashle.app.domain.util.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Implementação Android de Amigos, Convites e Reações (Cheers) usando Cloud Firestore.
 *
 * Respeita rigorosamente o plano gratuito Spark (zero índices compostos extras e
 * leituras enxutas apenas dos amigos aceitos e pedidos pendentes).
 */
class FirestoreFriendsRepository(
    private val authRepository: AuthRepository,
    private val socialProfileRepository: SocialProfileRepository
) : FriendsRepository {

    private val firestore get() = Firebase.firestore

    override fun observeFriendRelations(): Flow<List<FriendRelation>> = callbackFlow {
        val myUid = authRepository.getCurrentUser()?.uid
        if (myUid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val registration = firestore.collection(COL_FRIENDSHIPS)
            .whereArrayContains("participants", myUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener

                launch(Dispatchers.IO) {
                    val relations = snapshot.documents.mapNotNull { doc ->
                        val participants = (doc.get("participants") as? List<*>)
                            ?.filterIsInstance<String>()
                            ?: return@mapNotNull null
                        val otherUid = participants.firstOrNull { it != myUid }
                            ?: return@mapNotNull null
                        val requesterUid = doc.getString("requesterUid") ?: return@mapNotNull null
                        val statusRaw = doc.getString("status") ?: return@mapNotNull null
                        val status = FriendshipStatus.entries.firstOrNull { it.name == statusRaw }
                            ?: return@mapNotNull null
                        val updatedAt = doc.getLong("updatedAtEpochMillis") ?: 0L

                        val profile = fetchPublicProfile(otherUid)
                        FriendRelation(
                            pairId = doc.id,
                            friendUid = otherUid,
                            friendProfile = profile,
                            status = status,
                            isIncomingRequest = status == FriendshipStatus.PENDING && requesterUid != myUid,
                            updatedAtEpochMillis = updatedAt
                        )
                    }.sortedByDescending { it.updatedAtEpochMillis }

                    trySend(relations)
                }
            }

        awaitClose { registration.remove() }
    }

    override fun observeCheersForFriend(targetUid: String): Flow<List<AchievementCheer>> = callbackFlow {
        val registration = firestore.collection(COL_PUBLIC_PROFILES)
            .document(targetUid)
            .collection(COL_CHEERS)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val cheers = snapshot.documents.mapNotNull { doc ->
                    val senderUid = doc.getString("senderUid") ?: return@mapNotNull null
                    val senderName = doc.getString("senderName") ?: return@mapNotNull null
                    val achievementId = doc.getString("achievementId") ?: return@mapNotNull null
                    val emoji = doc.getString("emoji") ?: return@mapNotNull null
                    val createdAt = doc.getLong("createdAtEpochMillis") ?: 0L
                    AchievementCheer(
                        id = doc.id,
                        targetUid = targetUid,
                        senderUid = senderUid,
                        senderName = senderName,
                        achievementId = achievementId,
                        emoji = emoji,
                        createdAtEpochMillis = createdAt
                    )
                }.sortedByDescending { it.createdAtEpochMillis }
                trySend(cheers)
            }

        awaitClose { registration.remove() }
    }

    override suspend fun findUserByUsername(rawUsername: String): SocialProfile? = withContext(Dispatchers.IO) {
        val myUid = authRepository.getCurrentUser()?.uid ?: return@withContext null
        val normalized = rawUsername.trim().removePrefix("@").lowercase()
        if (!Regex("""^[a-z0-9_]{3,20}$""").matches(normalized)) return@withContext null

        runCatching {
            val usernameDoc = firestore.collection(COL_USERNAMES).document(normalized).get().await()
            if (!usernameDoc.exists()) return@runCatching null
            val targetUid = usernameDoc.getString("uid") ?: return@runCatching null
            if (targetUid == myUid) return@runCatching null
            val profile = fetchPublicProfile(targetUid) ?: return@runCatching null
            if (!profile.privacy.discoverableByUsername) return@runCatching null
            profile
        }.getOrNull()
    }

    override suspend fun sendFriendRequest(targetUid: String): FriendActionResult = withContext(Dispatchers.IO) {
        val myUid = authRepository.getCurrentUser()?.uid
            ?: return@withContext FriendActionResult.Error("Faça login para adicionar amigos.")
        if (myUid == targetUid) {
            return@withContext FriendActionResult.Error("Você não pode adicionar a si mesmo.")
        }

        val pairId = FriendshipUtils.pairId(myUid, targetUid)
        val docRef = firestore.collection(COL_FRIENDSHIPS).document(pairId)

        try {
            val existing = runCatching { docRef.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                val status = existing.getString("status")
                return@withContext if (status == FriendshipStatus.ACCEPTED.name) {
                    FriendActionResult.Error("Vocês já são amigos!")
                } else {
                    FriendActionResult.Error("Já existe um convite pendente entre vocês.")
                }
            }

            val now = DateTimeUtils.nowEpochMillis()
            val payload = mapOf(
                "participants" to FriendshipUtils.sortedParticipants(myUid, targetUid),
                "requesterUid" to myUid,
                "recipientUid" to targetUid,
                "status" to FriendshipStatus.PENDING.name,
                "createdAtEpochMillis" to now,
                "updatedAtEpochMillis" to now
            )
            docRef.set(payload).await()
            FriendActionResult.Success("Convite de amizade enviado!")
        } catch (_: Exception) {
            FriendActionResult.Error("Não foi possível enviar o convite agora. Tente novamente.")
        }
    }

    override suspend fun acceptFriendRequest(pairId: String): FriendActionResult = withContext(Dispatchers.IO) {
        try {
            val now = DateTimeUtils.nowEpochMillis()
            firestore.collection(COL_FRIENDSHIPS)
                .document(pairId)
                .update(
                    mapOf(
                        "status" to FriendshipStatus.ACCEPTED.name,
                        "updatedAtEpochMillis" to now
                    )
                )
                .await()
            FriendActionResult.Success("Amizade aceita! Agora vocês podem celebrar conquistas juntos.")
        } catch (_: Exception) {
            FriendActionResult.Error("Não foi possível aceitar o convite agora.")
        }
    }

    override suspend fun removeOrDeclineFriendship(pairId: String): FriendActionResult = withContext(Dispatchers.IO) {
        try {
            firestore.collection(COL_FRIENDSHIPS)
                .document(pairId)
                .delete()
                .await()
            FriendActionResult.Success("Relação removida com sucesso.")
        } catch (_: Exception) {
            FriendActionResult.Error("Não foi possível concluir a ação agora.")
        }
    }

    override suspend fun toggleCheer(
        targetUid: String,
        achievementId: String,
        emoji: String
    ): FriendActionResult = withContext(Dispatchers.IO) {
        val currentUser = authRepository.getCurrentUser()
            ?: return@withContext FriendActionResult.Error("Faça login para reagir.")
        if (emoji !in FriendshipUtils.ALLOWED_CHEER_EMOJIS) {
            return@withContext FriendActionResult.Error("Reação inválida.")
        }

        val myUid = currentUser.uid
        if (myUid == targetUid) {
            return@withContext FriendActionResult.Error("Você só pode reagir às conquistas de amigos.")
        }

        val myProfile = socialProfileRepository.getMySocialProfile()
        val senderName = myProfile?.displayName
            ?.takeIf { it.isNotBlank() }
            ?: currentUser.displayName?.takeIf { it.isNotBlank() }
            ?: "Amigo"

        val cheerDocId = FriendshipUtils.cheerId(myUid, achievementId)
        val docRef = firestore.collection(COL_PUBLIC_PROFILES)
            .document(targetUid)
            .collection(COL_CHEERS)
            .document(cheerDocId)

        try {
            val existing = runCatching { docRef.get().await() }.getOrNull()
            if (existing != null && existing.exists() && existing.getString("emoji") == emoji) {
                docRef.delete().await()
                return@withContext FriendActionResult.Success("Reação removida.")
            }

            docRef.set(
                mapOf(
                    "senderUid" to myUid,
                    "senderName" to senderName.take(60),
                    "achievementId" to achievementId,
                    "emoji" to emoji,
                    "createdAtEpochMillis" to DateTimeUtils.nowEpochMillis()
                )
            ).await()
            FriendActionResult.Success("Você reagiu com $emoji!")
        } catch (_: Exception) {
            FriendActionResult.Error("Não foi possível enviar a reação agora.")
        }
    }

    override suspend fun clearAllMyFriendships() {
        withContext(Dispatchers.IO) {
            val myUid = authRepository.getCurrentUser()?.uid ?: return@withContext
            runCatching {
                val friendships = firestore.collection(COL_FRIENDSHIPS)
                    .whereArrayContains("participants", myUid)
                    .get()
                    .await()

                friendships.documents.chunked(400).forEach { chunk ->
                    val batch = firestore.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }

                // Remove também reações recebidas no próprio perfil público
                val myCheers = firestore.collection(COL_PUBLIC_PROFILES)
                    .document(myUid)
                    .collection(COL_CHEERS)
                    .get()
                    .await()

                myCheers.documents.chunked(400).forEach { chunk ->
                    val batch = firestore.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
        }
    }

    private suspend fun fetchPublicProfile(uid: String): SocialProfile? = runCatching {
        firestore.collection(COL_PUBLIC_PROFILES)
            .document(uid)
            .get()
            .await()
            .toSocialProfileOrNull()
    }.getOrNull()

    private fun DocumentSnapshot.toSocialProfileOrNull(): SocialProfile? {
        if (!exists()) return null
        val uid = getString("uid") ?: id
        val username = getString("username") ?: return null
        val displayName = getString("displayName") ?: return null
        val rawAchievements = (get("unlockedAchievementIds") as? List<*>)
            ?.filterIsInstance<String>()
            .orEmpty()

        return SocialProfile(
            uid = uid,
            username = username,
            displayName = displayName,
            bio = getString("bio").orEmpty(),
            avatarColorIndex = (getLong("avatarColorIndex") ?: 0L).toInt().coerceIn(0, 5),
            privacy = SocialPrivacySettings(
                shareAchievements = getBoolean("shareAchievements") ?: true,
                shareProgressPercent = getBoolean("shareProgressPercent") ?: true,
                shareWeightDelta = getBoolean("shareWeightDelta") ?: false,
                shareCurrentWeight = getBoolean("shareCurrentWeight") ?: false,
                discoverableByUsername = getBoolean("discoverableByUsername") ?: true
            ),
            unlockedAchievementIds = rawAchievements,
            currentStreakDays = (getLong("currentStreakDays") ?: 0L).toInt().coerceAtLeast(0),
            goalProgressPercent = getLong("goalProgressPercent")?.toInt(),
            weightDeltaKg = getDouble("weightDeltaKg"),
            currentWeightKg = getDouble("currentWeightKg")
        )
    }

    private companion object {
        const val COL_FRIENDSHIPS = "friendships"
        const val COL_PUBLIC_PROFILES = "publicProfiles"
        const val COL_USERNAMES = "usernames"
        const val COL_CHEERS = "cheers"
    }
}

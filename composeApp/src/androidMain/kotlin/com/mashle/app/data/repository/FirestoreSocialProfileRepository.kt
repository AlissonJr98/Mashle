package com.mashle.app.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.firestore
import com.mashle.app.domain.model.AchievementSummary
import com.mashle.app.domain.model.SocialPrivacySettings
import com.mashle.app.domain.model.SocialProfile
import com.mashle.app.domain.model.SocialProfileSaveResult
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.SocialProfileRepository
import com.mashle.app.domain.util.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Implementação Android do perfil social no Cloud Firestore.
 *
 * PRIVACIDADE ESTRITA:
 * - Quando um interruptor de privacidade está desligado, o campo sensível correspondente
 *   NEM É GRAVADO no documento publicProfiles/{uid} (nem amigos conseguem ler pela API).
 * - Garante unicidade do @usuario através da coleção usernames/{username}.
 */
class FirestoreSocialProfileRepository(
    private val authRepository: AuthRepository
) : SocialProfileRepository {

    private val firestore get() = Firebase.firestore

    override fun observeMySocialProfile(): Flow<SocialProfile?> = callbackFlow {
        val uid = authRepository.getCurrentUser()?.uid
        if (uid == null) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val registration = firestore.collection(COL_PUBLIC_PROFILES)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                trySend(snapshot?.toSocialProfile())
            }

        awaitClose { registration.remove() }
    }

    override suspend fun getMySocialProfile(): SocialProfile? = withContext(Dispatchers.IO) {
        val uid = authRepository.getCurrentUser()?.uid ?: return@withContext null
        runCatching {
            firestore.collection(COL_PUBLIC_PROFILES)
                .document(uid)
                .get()
                .await()
                .toSocialProfile()
        }.getOrNull()
    }

    override suspend fun saveProfileDetails(
        username: String,
        displayName: String,
        bio: String,
        avatarColorIndex: Int,
        privacy: SocialPrivacySettings,
        achievementSummary: AchievementSummary
    ): SocialProfileSaveResult = withContext(Dispatchers.IO) {
        val uid = authRepository.getCurrentUser()?.uid
            ?: return@withContext SocialProfileSaveResult.Error("Faça login para salvar seu perfil.")

        val normalizedUsername = username.trim().removePrefix("@").lowercase()
        val safeName = displayName.trim().take(60)
        val safeBio = bio.trim().take(120)
        val safeColor = avatarColorIndex.coerceIn(0, 5)

        try {
            val currentProfile = getMySocialProfile()
            val oldUsername = currentProfile?.username

            // Se está criando ou trocando @usuario, verifica e reserva unicidade
            if (oldUsername != normalizedUsername) {
                val newUsernameRef = firestore.collection(COL_USERNAMES).document(normalizedUsername)
                val existingSnap = newUsernameRef.get().await()
                if (existingSnap.exists() && existingSnap.getString("uid") != uid) {
                    return@withContext SocialProfileSaveResult.Error(
                        "Este @$normalizedUsername já está em uso. Escolha outro."
                    )
                }

                // Reserva o novo @usuario
                newUsernameRef.set(
                    mapOf(
                        "uid" to uid,
                        "updatedAtEpochMillis" to DateTimeUtils.nowEpochMillis()
                    )
                ).await()

                // Libera o @usuario antigo (se existia)
                if (!oldUsername.isNullOrBlank() && oldUsername != normalizedUsername) {
                    runCatching {
                        firestore.collection(COL_USERNAMES).document(oldUsername).delete().await()
                    }
                }
            }

            val profile = buildSocialProfile(
                uid = uid,
                username = normalizedUsername,
                displayName = safeName,
                bio = safeBio,
                avatarColorIndex = safeColor,
                privacy = privacy,
                summary = achievementSummary
            )

            firestore.collection(COL_PUBLIC_PROFILES)
                .document(uid)
                .set(profile.toFirestoreMap())
                .await()

            SocialProfileSaveResult.Success(profile)
        } catch (_: Exception) {
            SocialProfileSaveResult.Error(
                "Não foi possível salvar seu perfil social agora. Verifique sua conexão e tente novamente."
            )
        }
    }

    override suspend fun updatePrivacy(
        privacy: SocialPrivacySettings,
        achievementSummary: AchievementSummary
    ): SocialProfileSaveResult = withContext(Dispatchers.IO) {
        val current = getMySocialProfile()
            ?: return@withContext SocialProfileSaveResult.Error(
                "Defina seu @usuario em \"Editar perfil\" primeiro para configurar o compartilhamento."
            )

        saveProfileDetails(
            username = current.username,
            displayName = current.displayName,
            bio = current.bio,
            avatarColorIndex = current.avatarColorIndex,
            privacy = privacy,
            achievementSummary = achievementSummary
        )
    }

    override suspend fun syncAchievementsToCloud(achievementSummary: AchievementSummary) {
        withContext(Dispatchers.IO) {
            val current = getMySocialProfile() ?: return@withContext
            val updated = buildSocialProfile(
                uid = current.uid,
                username = current.username,
                displayName = current.displayName,
                bio = current.bio,
                avatarColorIndex = current.avatarColorIndex,
                privacy = current.privacy,
                summary = achievementSummary
            )
            runCatching {
                firestore.collection(COL_PUBLIC_PROFILES)
                    .document(current.uid)
                    .set(updated.toFirestoreMap())
                    .await()
            }
        }
    }

    override suspend fun deleteMySocialProfile() {
        withContext(Dispatchers.IO) {
            val current = getMySocialProfile() ?: return@withContext
            runCatching {
                firestore.collection(COL_PUBLIC_PROFILES).document(current.uid).delete().await()
            }
            if (current.username.isNotBlank()) {
                runCatching {
                    firestore.collection(COL_USERNAMES).document(current.username).delete().await()
                }
            }
        }
    }

    private fun buildSocialProfile(
        uid: String,
        username: String,
        displayName: String,
        bio: String,
        avatarColorIndex: Int,
        privacy: SocialPrivacySettings,
        summary: AchievementSummary
    ): SocialProfile = SocialProfile(
        uid = uid,
        username = username,
        displayName = displayName,
        bio = bio,
        avatarColorIndex = avatarColorIndex,
        privacy = privacy,
        unlockedAchievementIds = if (privacy.shareAchievements) summary.unlockedIds else emptyList(),
        currentStreakDays = summary.currentStreakDays,
        goalProgressPercent = if (privacy.shareProgressPercent) summary.goalProgressPercent else null,
        weightDeltaKg = if (privacy.shareWeightDelta) summary.totalWeightDeltaKg else null,
        currentWeightKg = if (privacy.shareCurrentWeight) summary.latestWeightKg else null
    )

    private fun SocialProfile.toFirestoreMap(): Map<String, Any> = buildMap {
        put("uid", uid)
        put("username", username)
        put("displayName", displayName)
        put("bio", bio)
        put("avatarColorIndex", avatarColorIndex)
        put("shareAchievements", privacy.shareAchievements)
        put("shareProgressPercent", privacy.shareProgressPercent)
        put("shareWeightDelta", privacy.shareWeightDelta)
        put("shareCurrentWeight", privacy.shareCurrentWeight)
        put("discoverableByUsername", privacy.discoverableByUsername)
        put("unlockedAchievementIds", if (privacy.shareAchievements) unlockedAchievementIds else emptyList<String>())
        put("currentStreakDays", currentStreakDays)
        if (privacy.shareProgressPercent && goalProgressPercent != null) {
            put("goalProgressPercent", goalProgressPercent)
        }
        if (privacy.shareWeightDelta && weightDeltaKg != null) {
            put("weightDeltaKg", weightDeltaKg)
        }
        if (privacy.shareCurrentWeight && currentWeightKg != null) {
            put("currentWeightKg", currentWeightKg)
        }
        put("updatedAtEpochMillis", DateTimeUtils.nowEpochMillis())
    }

    private fun DocumentSnapshot.toSocialProfile(): SocialProfile? {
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
        const val COL_PUBLIC_PROFILES = "publicProfiles"
        const val COL_USERNAMES = "usernames"
    }
}

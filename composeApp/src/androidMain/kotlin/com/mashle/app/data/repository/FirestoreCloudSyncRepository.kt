package com.mashle.app.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.FriendsRepository
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.SocialProfileRepository
import com.mashle.app.domain.repository.SyncStatus
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.domain.util.AchievementEngine
import com.mashle.app.domain.util.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Implementação Android da sincronização privada com o Cloud Firestore.
 *
 * Estrutura na nuvem (100% privada — somente o próprio uid lê/escreve via firestore.rules):
 * - users/{uid}/private/profile
 * - users/{uid}/weights/{id}
 * - users/{uid}/measurements/{id}
 *
 * SEGURANÇA: nenhuma informação pessoal é enviada para logs, e falhas de rede nunca
 * impedem o uso offline do aplicativo.
 */
class FirestoreCloudSyncRepository(
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository,
    private val weightRepository: WeightRepository,
    private val measurementRepository: MeasurementRepository,
    private val preferencesRepository: PreferencesRepository,
    private val socialProfileRepository: SocialProfileRepository,
    private val friendsRepository: FriendsRepository
) : CloudSyncRepository {

    private val firestore get() = Firebase.firestore

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    override val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private var lastSyncedAtMillis: Long = 0L

    override suspend fun syncAllIfStale(minIntervalMillis: Long) {
        if (_syncStatus.value is SyncStatus.Syncing) return
        val elapsed = DateTimeUtils.nowEpochMillis() - lastSyncedAtMillis
        if (elapsed >= minIntervalMillis) {
            syncAll()
        }
    }

    override suspend fun syncAll() = withContext(Dispatchers.IO) {
        val uid = authRepository.getCurrentUser()?.uid ?: return@withContext
        _syncStatus.value = SyncStatus.Syncing

        val outcome = runCatching {
            syncProfile(uid)
            syncWeights(uid)
            syncMeasurements(uid)
            refreshSocialAchievements()
        }

        _syncStatus.value = if (outcome.isSuccess) {
            val now = DateTimeUtils.nowEpochMillis()
            lastSyncedAtMillis = now
            SyncStatus.Synced(now)
        } else {
            SyncStatus.Error("Sem conexão agora. Seus dados continuam salvos e sincronizam automaticamente ao reconectar.")
        }
    }

    override suspend fun pushProfile(profile: UserProfile) {
        withContext(Dispatchers.IO) {
            val uid = authRepository.getCurrentUser()?.uid ?: return@withContext
            runCatching {
                firestore.collection(COL_USERS)
                    .document(uid)
                    .collection(COL_PRIVATE)
                    .document(DOC_PROFILE)
                    .set(profile.toFirestoreMap())
                    .await()
                refreshSocialAchievements()
                markSyncedNow()
            }
        }
    }

    override suspend fun pushWeight(entry: WeightEntry) {
        if (entry.id <= 0L) return
        withContext(Dispatchers.IO) {
            val uid = authRepository.getCurrentUser()?.uid ?: return@withContext
            runCatching {
                firestore.collection(COL_USERS)
                    .document(uid)
                    .collection(COL_WEIGHTS)
                    .document(entry.id.toString())
                    .set(entry.toFirestoreMap())
                    .await()
                refreshSocialAchievements()
                markSyncedNow()
            }
        }
    }

    override suspend fun deleteWeight(id: Long) {
        if (id <= 0L) return
        withContext(Dispatchers.IO) {
            val uid = authRepository.getCurrentUser()?.uid ?: return@withContext
            runCatching {
                firestore.collection(COL_USERS)
                    .document(uid)
                    .collection(COL_WEIGHTS)
                    .document(id.toString())
                    .delete()
                    .await()
                refreshSocialAchievements()
                markSyncedNow()
            }
        }
    }

    override suspend fun pushMeasurement(entry: MeasurementEntry) {
        if (entry.id <= 0L || !entry.hasAnyMeasurement()) return
        withContext(Dispatchers.IO) {
            val uid = authRepository.getCurrentUser()?.uid ?: return@withContext
            runCatching {
                firestore.collection(COL_USERS)
                    .document(uid)
                    .collection(COL_MEASUREMENTS)
                    .document(entry.id.toString())
                    .set(entry.toFirestoreMap())
                    .await()
                refreshSocialAchievements()
                markSyncedNow()
            }
        }
    }

    override suspend fun deleteMeasurement(id: Long) {
        if (id <= 0L) return
        withContext(Dispatchers.IO) {
            val uid = authRepository.getCurrentUser()?.uid ?: return@withContext
            runCatching {
                firestore.collection(COL_USERS)
                    .document(uid)
                    .collection(COL_MEASUREMENTS)
                    .document(id.toString())
                    .delete()
                    .await()
                refreshSocialAchievements()
                markSyncedNow()
            }
        }
    }

    override suspend fun clearCloudPrivateData() {
        withContext(Dispatchers.IO) {
            val uid = authRepository.getCurrentUser()?.uid ?: return@withContext
            runCatching {
                val userDoc = firestore.collection(COL_USERS).document(uid)

                // Apaga todos os pesos em lotes
                val weightDocs = userDoc.collection(COL_WEIGHTS).get().await()
                deleteDocumentsInChunks(weightDocs.documents.map { it.reference })

                // Apaga todas as medidas em lotes
                val measureDocs = userDoc.collection(COL_MEASUREMENTS).get().await()
                deleteDocumentsInChunks(measureDocs.documents.map { it.reference })

                // Apaga perfil privado, amizades/reações e perfil social
                userDoc.collection(COL_PRIVATE).document(DOC_PROFILE).delete().await()
                friendsRepository.clearAllMyFriendships()
                socialProfileRepository.deleteMySocialProfile()
            }
        }
    }

    private suspend fun refreshSocialAchievements() {
        val summary = AchievementEngine.evaluate(
            profile = userProfileRepository.getProfile(),
            weights = weightRepository.getAll(),
            measurements = measurementRepository.getAll()
        )
        socialProfileRepository.syncAchievementsToCloud(summary)
    }

    private fun markSyncedNow() {
        val now = DateTimeUtils.nowEpochMillis()
        lastSyncedAtMillis = now
        _syncStatus.value = SyncStatus.Synced(now)
    }

    private suspend fun syncProfile(uid: String) {
        val docRef = firestore.collection(COL_USERS)
            .document(uid)
            .collection(COL_PRIVATE)
            .document(DOC_PROFILE)

        val remoteSnap = docRef.get().await()
        val localProfile = userProfileRepository.getProfile()

        val remoteProfile = if (remoteSnap.exists()) {
            val name = remoteSnap.getString("name")
            val birthDate = remoteSnap.getString("birthDateIso")
            val sexRaw = remoteSnap.getString("sex")
            val heightCm = remoteSnap.getDouble("heightCm")
            val targetWeightKg = remoteSnap.getDouble("targetWeightKg")
            if (name != null && birthDate != null && heightCm != null && targetWeightKg != null) {
                UserProfile(
                    name = name,
                    birthDateIso = birthDate,
                    sex = Sex.entries.firstOrNull { it.name == sexRaw } ?: Sex.OTHER,
                    heightCm = heightCm,
                    targetWeightKg = targetWeightKg
                )
            } else {
                null
            }
        } else {
            null
        }

        when {
            localProfile == null && remoteProfile != null -> {
                // Novo aparelho ou novo login: restaura perfil salvo na nuvem automaticamente!
                userProfileRepository.saveProfile(remoteProfile)
                preferencesRepository.setOnboardingCompleted(true)
            }

            localProfile != null && remoteProfile == null -> {
                // Primeira sincronização de um perfil criado localmente: envia para a nuvem
                docRef.set(localProfile.toFirestoreMap()).await()
            }

            localProfile != null && remoteProfile != null -> {
                // Mantém o perfil local sincronizado com a nuvem
                docRef.set(localProfile.toFirestoreMap()).await()
            }
        }
    }

    private suspend fun syncWeights(uid: String) {
        val collection = firestore.collection(COL_USERS)
            .document(uid)
            .collection(COL_WEIGHTS)

        val remoteSnap = collection.get().await()
        val remoteEntries = remoteSnap.documents.mapNotNull { doc ->
            val id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: return@mapNotNull null
            val weightKg = doc.getDouble("weightKg") ?: return@mapNotNull null
            val recordedAt = doc.getLong("recordedAtEpochMillis") ?: return@mapNotNull null
            val note = doc.getString("note")
            WeightEntry(
                id = id,
                weightKg = weightKg,
                recordedAtEpochMillis = recordedAt,
                note = note
            )
        }

        val localEntries = weightRepository.getAll()
        val localTimestamps = localEntries.map { it.recordedAtEpochMillis }.toHashSet()
        val remoteIds = remoteEntries.map { it.id }.toHashSet()

        // 1) Baixa da nuvem o que ainda não existe localmente
        remoteEntries.forEach { remote ->
            if (remote.recordedAtEpochMillis !in localTimestamps) {
                weightRepository.upsertWithId(remote)
            }
        }

        // 2) Envia para a nuvem o que existe localmente mas ainda não estava na nuvem
        localEntries.forEach { local ->
            if (local.id !in remoteIds) {
                collection.document(local.id.toString()).set(local.toFirestoreMap()).await()
            }
        }
    }

    private suspend fun syncMeasurements(uid: String) {
        val collection = firestore.collection(COL_USERS)
            .document(uid)
            .collection(COL_MEASUREMENTS)

        val remoteSnap = collection.get().await()
        val remoteEntries = remoteSnap.documents.mapNotNull { doc ->
            val id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: return@mapNotNull null
            val recordedAt = doc.getLong("recordedAtEpochMillis") ?: return@mapNotNull null
            val entry = MeasurementEntry(
                id = id,
                recordedAtEpochMillis = recordedAt,
                waistCm = doc.getDouble("waistCm"),
                hipCm = doc.getDouble("hipCm"),
                chestCm = doc.getDouble("chestCm"),
                armCm = doc.getDouble("armCm"),
                thighCm = doc.getDouble("thighCm"),
                neckCm = doc.getDouble("neckCm")
            )
            if (entry.hasAnyMeasurement()) entry else null
        }

        val localEntries = measurementRepository.getAll()
        val localTimestamps = localEntries.map { it.recordedAtEpochMillis }.toHashSet()
        val remoteIds = remoteEntries.map { it.id }.toHashSet()

        remoteEntries.forEach { remote ->
            if (remote.recordedAtEpochMillis !in localTimestamps) {
                measurementRepository.upsertWithId(remote)
            }
        }

        localEntries.forEach { local ->
            if (local.id !in remoteIds && local.hasAnyMeasurement()) {
                collection.document(local.id.toString()).set(local.toFirestoreMap()).await()
            }
        }
    }

    private suspend fun deleteDocumentsInChunks(refs: List<com.google.firebase.firestore.DocumentReference>) {
        refs.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }

    private fun UserProfile.toFirestoreMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "birthDateIso" to birthDateIso,
        "sex" to sex.name,
        "heightCm" to heightCm,
        "targetWeightKg" to targetWeightKg,
        "updatedAtEpochMillis" to DateTimeUtils.nowEpochMillis()
    )

    private fun WeightEntry.toFirestoreMap(): Map<String, Any?> = buildMap {
        put("id", id)
        put("weightKg", weightKg)
        put("recordedAtEpochMillis", recordedAtEpochMillis)
        note?.trim()?.takeIf { it.isNotEmpty() }?.let { put("note", it) }
        put("updatedAtEpochMillis", DateTimeUtils.nowEpochMillis())
    }

    private fun MeasurementEntry.toFirestoreMap(): Map<String, Any?> = buildMap {
        put("id", id)
        put("recordedAtEpochMillis", recordedAtEpochMillis)
        waistCm?.let { put("waistCm", it) }
        hipCm?.let { put("hipCm", it) }
        chestCm?.let { put("chestCm", it) }
        armCm?.let { put("armCm", it) }
        thighCm?.let { put("thighCm", it) }
        neckCm?.let { put("neckCm", it) }
        put("updatedAtEpochMillis", DateTimeUtils.nowEpochMillis())
    }

    private companion object {
        const val COL_USERS = "users"
        const val COL_PRIVATE = "private"
        const val DOC_PROFILE = "profile"
        const val COL_WEIGHTS = "weights"
        const val COL_MEASUREMENTS = "measurements"
    }
}

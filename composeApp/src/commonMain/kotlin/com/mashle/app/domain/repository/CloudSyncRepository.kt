package com.mashle.app.domain.repository

import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry
import kotlinx.coroutines.flow.StateFlow

/**
 * Estado atual da sincronização com a nuvem (Firebase Firestore).
 */
sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val atEpochMillis: Long) : SyncStatus
    data class Error(val message: String) : SyncStatus
}

/**
 * Contrato multiplataforma de sincronização privada na nuvem (offline-first).
 *
 * O banco criptografado local (SQLDelight + SQLCipher) continua sendo a fonte principal:
 * se o aparelho estiver sem internet, os dados são gravados localmente sem travar
 * e sincronizados assim que a conexão voltar.
 */
interface CloudSyncRepository {
    val syncStatus: StateFlow<SyncStatus>

    /** Sincroniza bidirecionalmente perfil, pesos e medidas do usuário logado. */
    suspend fun syncAll()

    /** Sincroniza automaticamente se passou o intervalo mínimo desde a última sincronização. */
    suspend fun syncAllIfStale(minIntervalMillis: Long = 30_000L)

    suspend fun pushProfile(profile: UserProfile)
    suspend fun pushWeight(entry: WeightEntry)
    suspend fun deleteWeight(id: Long)
    suspend fun pushMeasurement(entry: MeasurementEntry)
    suspend fun deleteMeasurement(id: Long)
    suspend fun clearCloudPrivateData()
}

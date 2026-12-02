package com.mashle.app.data.repository

import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.SyncStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Implementação base para iOS (será conectada ao Firebase iOS SDK no futuro).
 */
class IosCloudSyncRepository : CloudSyncRepository {
    override val syncStatus: StateFlow<SyncStatus> = MutableStateFlow(SyncStatus.Idle)
    override suspend fun syncAll() = Unit
    override suspend fun syncAllIfStale(minIntervalMillis: Long) = Unit
    override suspend fun pushProfile(profile: UserProfile) = Unit
    override suspend fun pushWeight(entry: WeightEntry) = Unit
    override suspend fun deleteWeight(id: Long) = Unit
    override suspend fun pushMeasurement(entry: MeasurementEntry) = Unit
    override suspend fun deleteMeasurement(id: Long) = Unit
    override suspend fun clearCloudPrivateData() = Unit
}

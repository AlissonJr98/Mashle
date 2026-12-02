package com.mashle.app.domain.repository

import com.mashle.app.domain.model.MeasurementEntry
import kotlinx.coroutines.flow.Flow

/**
 * Contrato de acesso aos registros de medidas corporais.
 */
interface MeasurementRepository {
    fun observeAll(): Flow<List<MeasurementEntry>>
    suspend fun getAll(): List<MeasurementEntry>
    suspend fun getById(id: Long): MeasurementEntry?
    suspend fun insert(entry: MeasurementEntry): Long
    suspend fun upsertWithId(entry: MeasurementEntry)
    suspend fun update(entry: MeasurementEntry)
    suspend fun deleteById(id: Long)
    suspend fun deleteAll()
}

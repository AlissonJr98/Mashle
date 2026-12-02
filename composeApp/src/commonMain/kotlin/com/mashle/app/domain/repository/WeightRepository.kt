package com.mashle.app.domain.repository

import com.mashle.app.domain.model.WeightEntry
import kotlinx.coroutines.flow.Flow

/**
 * Contrato de acesso aos registros de peso corporal.
 */
interface WeightRepository {
    fun observeAll(): Flow<List<WeightEntry>>
    suspend fun getAll(): List<WeightEntry>
    suspend fun getById(id: Long): WeightEntry?
    suspend fun insert(entry: WeightEntry): Long
    suspend fun upsertWithId(entry: WeightEntry)
    suspend fun update(entry: WeightEntry)
    suspend fun deleteById(id: Long)
    suspend fun deleteAll()
}

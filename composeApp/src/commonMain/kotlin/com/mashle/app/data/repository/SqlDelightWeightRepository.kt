package com.mashle.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.mashle.app.data.local.MashleDatabase
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.repository.WeightRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Implementação do repositório de peso corporal utilizando SQLDelight.
 */
class SqlDelightWeightRepository(
    private val database: MashleDatabase
) : WeightRepository {

    private val queries = database.mashleDatabaseQueries

    override fun observeAll(): Flow<List<WeightEntry>> =
        queries.selectAllWeights()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    WeightEntry(
                        id = row.id,
                        weightKg = row.weight_kg,
                        recordedAtEpochMillis = row.recorded_at_epoch_millis,
                        note = row.note
                    )
                }
            }

    override suspend fun getAll(): List<WeightEntry> = withContext(Dispatchers.IO) {
        queries.selectAllWeights().executeAsList().map { row ->
            WeightEntry(
                id = row.id,
                weightKg = row.weight_kg,
                recordedAtEpochMillis = row.recorded_at_epoch_millis,
                note = row.note
            )
        }
    }

    override suspend fun getById(id: Long): WeightEntry? = withContext(Dispatchers.IO) {
        queries.selectWeightById(id).executeAsOneOrNull()?.let { row ->
            WeightEntry(
                id = row.id,
                weightKg = row.weight_kg,
                recordedAtEpochMillis = row.recorded_at_epoch_millis,
                note = row.note
            )
        }
    }

    override suspend fun insert(entry: WeightEntry): Long = withContext(Dispatchers.IO) {
        queries.transactionWithResult {
            queries.insertWeight(
                weightKg = entry.weightKg,
                recordedAtEpochMillis = entry.recordedAtEpochMillis,
                note = entry.note?.trim()?.ifEmpty { null }
            )
            queries.lastInsertedRowId().executeAsOne()
        }
    }

    override suspend fun upsertWithId(entry: WeightEntry) {
        withContext(Dispatchers.IO) {
            queries.upsertWeightWithId(
                id = entry.id,
                weightKg = entry.weightKg,
                recordedAtEpochMillis = entry.recordedAtEpochMillis,
                note = entry.note?.trim()?.ifEmpty { null }
            )
        }
    }

    override suspend fun update(entry: WeightEntry) {
        withContext(Dispatchers.IO) {
            queries.updateWeight(
                weightKg = entry.weightKg,
                recordedAtEpochMillis = entry.recordedAtEpochMillis,
                note = entry.note?.trim()?.ifEmpty { null },
                id = entry.id
            )
        }
    }

    override suspend fun deleteById(id: Long) {
        withContext(Dispatchers.IO) {
            queries.deleteWeightById(id)
        }
    }

    override suspend fun deleteAll() {
        withContext(Dispatchers.IO) {
            queries.deleteAllWeights()
        }
    }
}

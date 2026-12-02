package com.mashle.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.mashle.app.data.local.MashleDatabase
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.repository.MeasurementRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Implementação do repositório de medidas corporais utilizando SQLDelight.
 */
class SqlDelightMeasurementRepository(
    private val database: MashleDatabase
) : MeasurementRepository {

    private val queries = database.mashleDatabaseQueries

    override fun observeAll(): Flow<List<MeasurementEntry>> =
        queries.selectAllMeasurements()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    MeasurementEntry(
                        id = row.id,
                        recordedAtEpochMillis = row.recorded_at_epoch_millis,
                        waistCm = row.waist_cm,
                        hipCm = row.hip_cm,
                        chestCm = row.chest_cm,
                        armCm = row.arm_cm,
                        thighCm = row.thigh_cm,
                        neckCm = row.neck_cm
                    )
                }
            }

    override suspend fun getAll(): List<MeasurementEntry> = withContext(Dispatchers.IO) {
        queries.selectAllMeasurements().executeAsList().map { row ->
            MeasurementEntry(
                id = row.id,
                recordedAtEpochMillis = row.recorded_at_epoch_millis,
                waistCm = row.waist_cm,
                hipCm = row.hip_cm,
                chestCm = row.chest_cm,
                armCm = row.arm_cm,
                thighCm = row.thigh_cm,
                neckCm = row.neck_cm
            )
        }
    }

    override suspend fun getById(id: Long): MeasurementEntry? = withContext(Dispatchers.IO) {
        queries.selectMeasurementById(id).executeAsOneOrNull()?.let { row ->
            MeasurementEntry(
                id = row.id,
                recordedAtEpochMillis = row.recorded_at_epoch_millis,
                waistCm = row.waist_cm,
                hipCm = row.hip_cm,
                chestCm = row.chest_cm,
                armCm = row.arm_cm,
                thighCm = row.thigh_cm,
                neckCm = row.neck_cm
            )
        }
    }

    override suspend fun insert(entry: MeasurementEntry): Long = withContext(Dispatchers.IO) {
        queries.transactionWithResult {
            queries.insertMeasurement(
                recordedAtEpochMillis = entry.recordedAtEpochMillis,
                waistCm = entry.waistCm,
                hipCm = entry.hipCm,
                chestCm = entry.chestCm,
                armCm = entry.armCm,
                thighCm = entry.thighCm,
                neckCm = entry.neckCm
            )
            queries.lastInsertedRowId().executeAsOne()
        }
    }

    override suspend fun upsertWithId(entry: MeasurementEntry) {
        withContext(Dispatchers.IO) {
            queries.upsertMeasurementWithId(
                id = entry.id,
                recordedAtEpochMillis = entry.recordedAtEpochMillis,
                waistCm = entry.waistCm,
                hipCm = entry.hipCm,
                chestCm = entry.chestCm,
                armCm = entry.armCm,
                thighCm = entry.thighCm,
                neckCm = entry.neckCm
            )
        }
    }

    override suspend fun update(entry: MeasurementEntry) {
        withContext(Dispatchers.IO) {
            queries.updateMeasurement(
                recordedAtEpochMillis = entry.recordedAtEpochMillis,
                waistCm = entry.waistCm,
                hipCm = entry.hipCm,
                chestCm = entry.chestCm,
                armCm = entry.armCm,
                thighCm = entry.thighCm,
                neckCm = entry.neckCm,
                id = entry.id
            )
        }
    }

    override suspend fun deleteById(id: Long) {
        withContext(Dispatchers.IO) {
            queries.deleteMeasurementById(id)
        }
    }

    override suspend fun deleteAll() {
        withContext(Dispatchers.IO) {
            queries.deleteAllMeasurements()
        }
    }
}

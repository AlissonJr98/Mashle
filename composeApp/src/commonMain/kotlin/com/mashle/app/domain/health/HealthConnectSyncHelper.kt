package com.mashle.app.domain.health

import com.mashle.app.domain.model.WeightEntry
import kotlin.math.abs

/**
 * Utilitário puro KMP para deduplicar e validar pesagens na sincronização em mão dupla
 * com o Android Health Connect (importação e exportação sem duplicatas).
 */
object HealthConnectSyncHelper {

    private const val DUPLICATE_TIME_WINDOW_MS = 60_000L
    private const val DUPLICATE_WEIGHT_TOLERANCE_KG = 0.05

    fun isValidWeightKg(weightKg: Double): Boolean =
        weightKg.isFinite() && weightKg in 20.0..400.0

    fun isDuplicate(
        timeA: Long,
        weightA: Double,
        timeB: Long,
        weightB: Double
    ): Boolean =
        abs(timeA - timeB) <= DUPLICATE_TIME_WINDOW_MS &&
            abs(weightA - weightB) <= DUPLICATE_WEIGHT_TOLERANCE_KG

    /**
     * Filtra registros vindos do Health Connect removendo inválidos e os que já existem no Mashle.
     */
    fun filterNewWeightsForImport(
        incoming: List<ImportedHealthWeight>,
        existingLocal: List<WeightEntry>
    ): List<ImportedHealthWeight> {
        val accepted = mutableListOf<ImportedHealthWeight>()
        incoming
            .filter { isValidWeightKg(it.weightKg) }
            .sortedBy { it.recordedAtEpochMillis }
            .forEach { candidate ->
                val existsLocally = existingLocal.any { existing ->
                    isDuplicate(
                        existing.recordedAtEpochMillis,
                        existing.weightKg,
                        candidate.recordedAtEpochMillis,
                        candidate.weightKg
                    )
                }
                val existsInBatch = accepted.any { prev ->
                    isDuplicate(
                        prev.recordedAtEpochMillis,
                        prev.weightKg,
                        candidate.recordedAtEpochMillis,
                        candidate.weightKg
                    )
                }
                if (!existsLocally && !existsInBatch) {
                    accepted.add(candidate)
                }
            }
        return accepted
    }

    /**
     * Filtra pesagens locais do Mashle que ainda não existem no Health Connect (evitando duplicatas).
     */
    fun filterNewWeightsForExport(
        localCandidates: List<ImportedHealthWeight>,
        existingInHealthConnect: List<ImportedHealthWeight>
    ): List<ImportedHealthWeight> {
        val toExport = mutableListOf<ImportedHealthWeight>()
        localCandidates
            .filter { isValidWeightKg(it.weightKg) }
            .sortedBy { it.recordedAtEpochMillis }
            .forEach { candidate ->
                val existsRemotely = existingInHealthConnect.any { remote ->
                    isDuplicate(
                        remote.recordedAtEpochMillis,
                        remote.weightKg,
                        candidate.recordedAtEpochMillis,
                        candidate.weightKg
                    )
                }
                val existsInBatch = toExport.any { prev ->
                    isDuplicate(
                        prev.recordedAtEpochMillis,
                        prev.weightKg,
                        candidate.recordedAtEpochMillis,
                        candidate.weightKg
                    )
                }
                if (!existsRemotely && !existsInBatch) {
                    toExport.add(candidate)
                }
            }
        return toExport
    }
}

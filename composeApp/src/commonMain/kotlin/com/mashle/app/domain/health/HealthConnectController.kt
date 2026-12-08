package com.mashle.app.domain.health

/**
 * Pesagem trocada com balanças inteligentes / apps conectados via Android Health Connect.
 */
data class ImportedHealthWeight(
    val weightKg: Double,
    val recordedAtEpochMillis: Long
)

sealed interface HealthConnectSyncResult {
    data class Success(val weights: List<ImportedHealthWeight>) : HealthConnectSyncResult
    data class Unavailable(val reason: String) : HealthConnectSyncResult
    data class Error(val message: String) : HealthConnectSyncResult
}

sealed interface HealthConnectExportResult {
    data class Success(val exportedCount: Int, val skippedDuplicates: Int) : HealthConnectExportResult
    data class Unavailable(val reason: String) : HealthConnectExportResult
    data class Error(val message: String) : HealthConnectExportResult
}

/**
 * Contrato multiplataforma opcional para sincronizar pesagens com o Android Health Connect
 * (leitura de balanças inteligentes e envio opcional de pesagens manuais).
 */
interface HealthConnectController {
    fun syncRecentWeights(onResult: (HealthConnectSyncResult) -> Unit)

    fun exportWeights(
        weights: List<ImportedHealthWeight>,
        onResult: (HealthConnectExportResult) -> Unit
    )
}

object UnavailableHealthConnectController : HealthConnectController {
    override fun syncRecentWeights(onResult: (HealthConnectSyncResult) -> Unit) {
        onResult(
            HealthConnectSyncResult.Unavailable(
                "Integração com Health Connect disponível apenas no Android."
            )
        )
    }

    override fun exportWeights(
        weights: List<ImportedHealthWeight>,
        onResult: (HealthConnectExportResult) -> Unit
    ) {
        onResult(
            HealthConnectExportResult.Unavailable(
                "Integração com Health Connect disponível apenas no Android."
            )
        )
    }
}

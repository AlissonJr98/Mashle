package com.mashle.app.domain.health

/**
 * Pesagem importada de balanças inteligentes / apps conectados via Android Health Connect.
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

/**
 * Contrato multiplataforma opcional para sincronizar pesagens do Android Health Connect.
 */
interface HealthConnectController {
    fun syncRecentWeights(onResult: (HealthConnectSyncResult) -> Unit)
}

object UnavailableHealthConnectController : HealthConnectController {
    override fun syncRecentWeights(onResult: (HealthConnectSyncResult) -> Unit) {
        onResult(
            HealthConnectSyncResult.Unavailable(
                "Integração com Health Connect disponível apenas no Android."
            )
        )
    }
}

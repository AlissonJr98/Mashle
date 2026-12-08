package com.mashle.app.android.health

import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AppCompatActivity
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Mass
import androidx.lifecycle.lifecycleScope
import com.mashle.app.domain.health.HealthConnectController
import com.mashle.app.domain.health.HealthConnectExportResult
import com.mashle.app.domain.health.HealthConnectSyncHelper
import com.mashle.app.domain.health.HealthConnectSyncResult
import com.mashle.app.domain.health.ImportedHealthWeight
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Implementação Android oficial e 100% gratuita usando AndroidX Health Connect:
 * - Importação: lê registros de peso (READ_WEIGHT) de balanças inteligentes e apps conectados.
 * - Exportação (opcional): envia pesagens manuais do Mashle (WRITE_WEIGHT) sem duplicar registros.
 */
class AndroidHealthConnectController(
    private val activity: AppCompatActivity
) : HealthConnectController {

    private sealed interface PendingAction {
        data class Import(val onResult: (HealthConnectSyncResult) -> Unit) : PendingAction
        data class Export(
            val weights: List<ImportedHealthWeight>,
            val onResult: (HealthConnectExportResult) -> Unit
        ) : PendingAction
    }

    private val readPermissions = setOf(
        HealthPermission.getReadPermission(WeightRecord::class)
    )

    private val readWritePermissions = setOf(
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getWritePermission(WeightRecord::class)
    )

    private var pendingAction: PendingAction? = null

    private val permissionLauncher: ActivityResultLauncher<Set<String>> =
        activity.registerForActivityResult(
            PermissionController.createRequestPermissionResultContract()
        ) { granted ->
            val action = pendingAction
            pendingAction = null
            when (action) {
                is PendingAction.Import -> {
                    if (granted.containsAll(readPermissions)) {
                        readWeightsFromClient(action.onResult)
                    } else {
                        action.onResult(
                            HealthConnectSyncResult.Error(
                                "Permissão de leitura de peso não concedida no Health Connect."
                            )
                        )
                    }
                }

                is PendingAction.Export -> {
                    if (granted.containsAll(readWritePermissions)) {
                        writeWeightsToClient(action.weights, action.onResult)
                    } else {
                        action.onResult(
                            HealthConnectExportResult.Error(
                                "Permissão de leitura e escrita de peso não concedida no Health Connect."
                            )
                        )
                    }
                }

                null -> Unit
            }
        }

    override fun syncRecentWeights(onResult: (HealthConnectSyncResult) -> Unit) {
        val unavailableReason = checkAvailabilityMessage()
        if (unavailableReason != null) {
            onResult(HealthConnectSyncResult.Unavailable(unavailableReason))
            return
        }

        activity.lifecycleScope.launch {
            try {
                val client = HealthConnectClient.getOrCreate(activity)
                val granted = client.permissionController.getGrantedPermissions()
                if (granted.containsAll(readPermissions)) {
                    readWeightsFromClient(onResult)
                } else {
                    pendingAction = PendingAction.Import(onResult)
                    permissionLauncher.launch(readPermissions)
                }
            } catch (_: Exception) {
                onResult(
                    HealthConnectSyncResult.Error(
                        "Não foi possível conectar ao Health Connect agora."
                    )
                )
            }
        }
    }

    override fun exportWeights(
        weights: List<ImportedHealthWeight>,
        onResult: (HealthConnectExportResult) -> Unit
    ) {
        val unavailableReason = checkAvailabilityMessage()
        if (unavailableReason != null) {
            onResult(HealthConnectExportResult.Unavailable(unavailableReason))
            return
        }

        if (weights.isEmpty()) {
            onResult(HealthConnectExportResult.Success(exportedCount = 0, skippedDuplicates = 0))
            return
        }

        activity.lifecycleScope.launch {
            try {
                val client = HealthConnectClient.getOrCreate(activity)
                val granted = client.permissionController.getGrantedPermissions()
                if (granted.containsAll(readWritePermissions)) {
                    writeWeightsToClient(weights, onResult)
                } else {
                    pendingAction = PendingAction.Export(weights, onResult)
                    permissionLauncher.launch(readWritePermissions)
                }
            } catch (_: Exception) {
                onResult(
                    HealthConnectExportResult.Error(
                        "Não foi possível conectar ao Health Connect agora."
                    )
                )
            }
        }
    }

    private fun checkAvailabilityMessage(): String? = when (
        HealthConnectClient.getSdkStatus(activity, PROVIDER_PACKAGE)
    ) {
        HealthConnectClient.SDK_UNAVAILABLE ->
            "O Health Connect não é suportado nesta versão/aparelho Android."
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
            "Instale ou atualize o app \"Conexão Saúde\" (Health Connect) na Play Store para sincronizar balanças inteligentes."
        else -> null
    }

    private fun readWeightsFromClient(onResult: (HealthConnectSyncResult) -> Unit) {
        activity.lifecycleScope.launch {
            try {
                val client = HealthConnectClient.getOrCreate(activity)
                val imported = readRecentHealthWeights(client)
                onResult(HealthConnectSyncResult.Success(imported))
            } catch (_: Exception) {
                onResult(
                    HealthConnectSyncResult.Error(
                        "Erro ao ler os registros de peso do Health Connect."
                    )
                )
            }
        }
    }

    private fun writeWeightsToClient(
        localCandidates: List<ImportedHealthWeight>,
        onResult: (HealthConnectExportResult) -> Unit
    ) {
        activity.lifecycleScope.launch {
            try {
                val client = HealthConnectClient.getOrCreate(activity)
                val existingRemote = readRecentHealthWeights(client)
                val toExport = HealthConnectSyncHelper.filterNewWeightsForExport(
                    localCandidates = localCandidates,
                    existingInHealthConnect = existingRemote
                )
                val skipped = (localCandidates.size - toExport.size).coerceAtLeast(0)

                if (toExport.isEmpty()) {
                    onResult(HealthConnectExportResult.Success(exportedCount = 0, skippedDuplicates = skipped))
                    return@launch
                }

                val zoneRules = ZoneId.systemDefault().rules
                val records = toExport.map { item ->
                    val instant = Instant.ofEpochMilli(item.recordedAtEpochMillis)
                    WeightRecord(
                        time = instant,
                        zoneOffset = zoneRules.getOffset(instant),
                        weight = Mass.kilograms(item.weightKg),
                        metadata = Metadata.manualEntry()
                    )
                }

                // Insere em lotes moderados para respeitar limites de IPC do Android
                records.chunked(50).forEach { batch ->
                    client.insertRecords(batch)
                }
                onResult(
                    HealthConnectExportResult.Success(
                        exportedCount = records.size,
                        skippedDuplicates = skipped
                    )
                )
            } catch (_: Exception) {
                onResult(
                    HealthConnectExportResult.Error(
                        "Erro ao enviar os registros de peso para o Health Connect."
                    )
                )
            }
        }
    }

    private suspend fun readRecentHealthWeights(client: HealthConnectClient): List<ImportedHealthWeight> {
        val end = Instant.now()
        val start = end.minus(LOOKBACK_DAYS, ChronoUnit.DAYS)
        val response = client.readRecords(
            ReadRecordsRequest(
                recordType = WeightRecord::class,
                timeRangeFilter = TimeRangeFilter.between(start, end)
            )
        )
        return response.records.mapNotNull { record ->
            val kg = record.weight.inKilograms
            if (!HealthConnectSyncHelper.isValidWeightKg(kg)) return@mapNotNull null
            ImportedHealthWeight(
                weightKg = kg,
                recordedAtEpochMillis = record.time.toEpochMilli()
            )
        }
    }

    private companion object {
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
        const val LOOKBACK_DAYS = 180L
    }
}

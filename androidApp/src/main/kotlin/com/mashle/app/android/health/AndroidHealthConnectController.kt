package com.mashle.app.android.health

import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AppCompatActivity
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import com.mashle.app.domain.health.HealthConnectController
import com.mashle.app.domain.health.HealthConnectSyncResult
import com.mashle.app.domain.health.ImportedHealthWeight
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Implementação Android oficial e 100% gratuita usando AndroidX Health Connect:
 * - Lê apenas registros de peso (READ_WEIGHT) com consentimento explícito do usuário.
 * - Traz pesagens de balanças inteligentes (Xiaomi, Garmin, Samsung Health, Google Fit, etc.).
 * - Trata de forma amigável aparelhos sem o app Health Connect instalado.
 */
class AndroidHealthConnectController(
    private val activity: AppCompatActivity
) : HealthConnectController {

    private val requiredPermissions = setOf(
        HealthPermission.getReadPermission(WeightRecord::class)
    )

    private var pendingCallback: ((HealthConnectSyncResult) -> Unit)? = null

    private val permissionLauncher: ActivityResultLauncher<Set<String>> =
        activity.registerForActivityResult(
            PermissionController.createRequestPermissionResultContract()
        ) { granted ->
            val callback = pendingCallback
            pendingCallback = null
            if (callback == null) return@registerForActivityResult

            if (granted.containsAll(requiredPermissions)) {
                readWeightsFromClient(callback)
            } else {
                callback(
                    HealthConnectSyncResult.Error(
                        "Permissão de leitura de peso não concedida no Health Connect."
                    )
                )
            }
        }

    override fun syncRecentWeights(onResult: (HealthConnectSyncResult) -> Unit) {
        val status = HealthConnectClient.getSdkStatus(activity, PROVIDER_PACKAGE)
        when (status) {
            HealthConnectClient.SDK_UNAVAILABLE -> {
                onResult(
                    HealthConnectSyncResult.Unavailable(
                        "O Health Connect não é suportado nesta versão/aparelho Android."
                    )
                )
                return
            }

            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                onResult(
                    HealthConnectSyncResult.Unavailable(
                        "Instale ou atualize o app \"Conexão Saúde\" (Health Connect) na Play Store para sincronizar balanças inteligentes."
                    )
                )
                return
            }
        }

        activity.lifecycleScope.launch {
            try {
                val client = HealthConnectClient.getOrCreate(activity)
                val granted = client.permissionController.getGrantedPermissions()
                if (granted.containsAll(requiredPermissions)) {
                    readWeightsFromClient(onResult)
                } else {
                    pendingCallback = onResult
                    permissionLauncher.launch(requiredPermissions)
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

    private fun readWeightsFromClient(onResult: (HealthConnectSyncResult) -> Unit) {
        activity.lifecycleScope.launch {
            try {
                val client = HealthConnectClient.getOrCreate(activity)
                val end = Instant.now()
                val start = end.minus(LOOKBACK_DAYS, ChronoUnit.DAYS)
                val response = client.readRecords(
                    ReadRecordsRequest(
                        recordType = WeightRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(start, end)
                    )
                )
                val imported = response.records.mapNotNull { record ->
                    val kg = record.weight.inKilograms
                    if (!kg.isFinite() || kg < 20.0 || kg > 400.0) return@mapNotNull null
                    ImportedHealthWeight(
                        weightKg = kg,
                        recordedAtEpochMillis = record.time.toEpochMilli()
                    )
                }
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

    private companion object {
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
        const val LOOKBACK_DAYS = 180L
    }
}

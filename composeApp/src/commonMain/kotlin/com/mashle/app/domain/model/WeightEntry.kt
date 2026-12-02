package com.mashle.app.domain.model

/**
 * Um registro individual de peso corporal.
 *
 * @property id Identificador único gerado automaticamente pelo banco.
 * @property weightKg Peso sempre armazenado em quilogramas (kg).
 * @property recordedAtEpochMillis Data e hora do registro em milissegundos (UTC).
 * @property note Observação opcional escrita pelo usuário (ex.: "Em jejum").
 */
data class WeightEntry(
    val id: Long = 0L,
    val weightKg: Double,
    val recordedAtEpochMillis: Long,
    val note: String? = null
)

package com.mashle.app.domain.model

import kotlinx.serialization.Serializable

/**
 * Metadados de uma foto de progresso corporal armazenada 100% localmente
 * no diretório privado interno do aplicativo (nunca enviada à nuvem nem exposta na galeria).
 */
@Serializable
data class ProgressPhoto(
    val id: String,
    val fileName: String,
    val takenAtEpochMillis: Long,
    val label: String = "",
    val weightKgSnapshot: Double? = null
)

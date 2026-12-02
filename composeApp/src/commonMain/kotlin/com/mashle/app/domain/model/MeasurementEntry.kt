package com.mashle.app.domain.model

/**
 * Um registro de medidas corporais em uma data/hora específica.
 * Todas as medidas são armazenadas em centímetros (cm) e são opcionais individualmente,
 * permitindo registrar apenas as regiões medidas naquele dia.
 */
data class MeasurementEntry(
    val id: Long = 0L,
    val recordedAtEpochMillis: Long,
    val waistCm: Double? = null,
    val hipCm: Double? = null,
    val chestCm: Double? = null,
    val armCm: Double? = null,
    val thighCm: Double? = null,
    val neckCm: Double? = null
) {
    /** Indica se pelo menos uma medida foi preenchida neste registro. */
    fun hasAnyMeasurement(): Boolean =
        waistCm != null ||
            hipCm != null ||
            chestCm != null ||
            armCm != null ||
            thighCm != null ||
            neckCm != null
}

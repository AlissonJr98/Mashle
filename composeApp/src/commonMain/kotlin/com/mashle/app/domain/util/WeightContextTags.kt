package com.mashle.app.domain.util

import kotlin.math.roundToInt

/**
 * Resultado da separação entre tags rápidas e texto livre salvos no campo `note` de WeightEntry.
 */
data class ParsedWeightNote(
    val tags: Set<String>,
    val freeText: String
)

/**
 * Tags rápidas de contexto para registros de peso + cálculo de meta diária de hidratação.
 *
 * Mantém 100% compatibilidade com o banco SQLDelight e com as regras do Cloud Firestore
 * sem precisar de migração de esquema.
 */
object WeightContextTags {

    val AVAILABLE_TAGS: List<String> = listOf(
        "Em jejum",
        "Manhã",
        "Pós-treino",
        "Noite",
        "Fim de semana",
        "Após refeição"
    )

    private val TAG_PREFIX_REGEX = Regex("""^\[([^\[\]]+)]\s*""")

    fun parse(rawNote: String?): ParsedWeightNote {
        if (rawNote.isNullOrBlank()) return ParsedWeightNote(emptySet(), "")
        var remaining = rawNote.trim()
        val foundTags = linkedSetOf<String>()

        while (true) {
            val match = TAG_PREFIX_REGEX.find(remaining) ?: break
            val candidate = match.groupValues[1].trim()
            if (candidate in AVAILABLE_TAGS) {
                foundTags.add(candidate)
                remaining = remaining.substring(match.range.last + 1)
            } else {
                break
            }
        }
        return ParsedWeightNote(tags = foundTags, freeText = remaining.trim())
    }

    fun compose(tags: Set<String>, freeText: String, maxLength: Int = 200): String? {
        val orderedTags = AVAILABLE_TAGS.filter { it in tags }
        val tagPrefix = orderedTags.joinToString(" ") { "[$it]" }
        val cleanText = freeText.trim()
        val combined = when {
            tagPrefix.isEmpty() && cleanText.isEmpty() -> return null
            tagPrefix.isEmpty() -> cleanText
            cleanText.isEmpty() -> tagPrefix
            else -> "$tagPrefix $cleanText"
        }
        return combined.take(maxLength)
    }

    /**
     * Calcula a meta diária recomendada de água (35 ml/kg), arredondada para múltiplos de 50 ml
     * e limitada entre 1.500 ml e 4.500 ml.
     */
    fun recommendedDailyWaterMl(weightKg: Double?): Int {
        val baseWeight = weightKg?.takeIf { it.isFinite() && it in 20.0..400.0 } ?: 70.0
        val raw = (baseWeight * 35.0).coerceIn(1500.0, 4500.0)
        return ((raw / 50.0).roundToInt() * 50)
    }
}

package com.mashle.app.domain.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WeightContextTagsTest {

    @Test
    fun compoeEExtraiTagsENotaLivreCorretamente() {
        val composed = WeightContextTags.compose(
            tags = setOf("Pós-treino", "Em jejum"),
            freeText = "Me senti muito bem hoje"
        )
        assertEquals("[Em jejum] [Pós-treino] Me senti muito bem hoje", composed)

        val parsed = WeightContextTags.parse(composed)
        assertEquals(setOf("Em jejum", "Pós-treino"), parsed.tags)
        assertEquals("Me senti muito bem hoje", parsed.freeText)
    }

    @Test
    fun preservaNotaAntigaSemTagsERetornaNuloQuandoVazio() {
        assertNull(WeightContextTags.compose(emptySet(), "   "))

        val legacy = WeightContextTags.parse("Nota antiga sem colchetes")
        assertEquals(emptySet(), legacy.tags)
        assertEquals("Nota antiga sem colchetes", legacy.freeText)
    }

    @Test
    fun calculaMetaDiariaDeAguaPeloPeso() {
        // 70 kg * 35 ml = 2450 ml
        assertEquals(2450, WeightContextTags.recommendedDailyWaterMl(70.0))
        // 80 kg * 35 ml = 2800 ml
        assertEquals(2800, WeightContextTags.recommendedDailyWaterMl(80.0))
        // Sem peso -> padrão 70 kg = 2450 ml
        assertEquals(2450, WeightContextTags.recommendedDailyWaterMl(null))
        // Limites mínimo e máximo
        assertEquals(1500, WeightContextTags.recommendedDailyWaterMl(30.0))
        assertEquals(4500, WeightContextTags.recommendedDailyWaterMl(180.0))
    }
}

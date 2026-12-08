package com.mashle.app.domain.health

import com.mashle.app.domain.model.WeightEntry
import kotlin.test.Test
import kotlin.test.assertEquals

class HealthConnectSyncHelperTest {

    @Test
    fun `filtra duplicatas e valores invalidos na importacao`() {
        val existing = listOf(
            WeightEntry(1L, 80.0, 1_700_000_000_000L, null)
        )
        val incoming = listOf(
            ImportedHealthWeight(80.02, 1_700_000_030_000L), // duplicata (30s e 0.02 kg)
            ImportedHealthWeight(79.5, 1_700_086_400_000L),  // novo válido
            ImportedHealthWeight(79.51, 1_700_086_410_000L), // duplicata dentro do próprio lote
            ImportedHealthWeight(5.0, 1_700_172_800_000L)    // inválido (< 20 kg)
        )

        val result = HealthConnectSyncHelper.filterNewWeightsForImport(incoming, existing)
        assertEquals(1, result.size)
        assertEquals(79.5, result.first().weightKg)
    }

    @Test
    fun `filtra duplicatas na exportacao para Health Connect`() {
        val remote = listOf(
            ImportedHealthWeight(82.4, 1_700_000_000_000L)
        )
        val local = listOf(
            ImportedHealthWeight(82.4, 1_700_000_020_000L), // já existe no HC
            ImportedHealthWeight(81.9, 1_700_090_000_000L), // novo -> deve exportar
            ImportedHealthWeight(81.5, 1_700_180_000_000L)  // novo -> deve exportar
        )

        val toExport = HealthConnectSyncHelper.filterNewWeightsForExport(local, remote)
        assertEquals(2, toExport.size)
        assertEquals(81.9, toExport[0].weightKg)
        assertEquals(81.5, toExport[1].weightKg)
    }
}

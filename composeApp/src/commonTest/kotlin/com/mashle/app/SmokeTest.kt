package com.mashle.app

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Primeiro teste unitário de verificação (smoke test).
 * Serve para confirmar que a execução de testes no módulo compartilhado funciona.
 */
class SmokeTest {

    @Test
    fun ambienteDeTestesFunciona() {
        assertEquals(4, 2 + 2)
    }
}

package com.mashle.app

/**
 * Contrato multiplataforma (expect) que retorna o nome do sistema operacional atual.
 *
 * Em Kotlin Multiplatform:
 * - "expect" declara O QUE precisamos, no código compartilhado (commonMain).
 * - "actual" implementa COMO isso funciona em cada sistema (androidMain e iosMain).
 *
 * Usaremos expect/actual no projeto apenas quando realmente precisarmos acessar
 * algo específico do sistema (como banco criptografado e biometria).
 */
expect fun getPlatformName(): String

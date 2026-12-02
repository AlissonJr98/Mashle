package com.mashle.app.domain.model

/**
 * Preferências simples e NÃO SENSÍVEIS do aplicativo.
 *
 * SEGURANÇA: nunca guardamos nome, peso, medidas ou data de nascimento aqui —
 * esses dados pessoais ficam exclusivamente no banco SQLDelight (que será criptografado na Etapa 9).
 */
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val onboardingCompleted: Boolean = false,
    val biometricLockEnabled: Boolean = false
)

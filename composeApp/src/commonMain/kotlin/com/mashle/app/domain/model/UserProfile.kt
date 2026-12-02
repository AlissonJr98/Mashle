package com.mashle.app.domain.model

/**
 * Perfil pessoal do usuário salvo localmente no banco de dados.
 *
 * @property name Nome escolhido pelo usuário.
 * @property birthDateIso Data de nascimento no formato ISO-8601 (AAAA-MM-DD), ex.: "1998-05-14".
 * @property sex Sexo informado no onboarding.
 * @property heightCm Altura sempre armazenada em centímetros (cm).
 * @property targetWeightKg Meta de peso sempre armazenada em quilogramas (kg).
 */
data class UserProfile(
    val name: String,
    val birthDateIso: String,
    val sex: Sex,
    val heightCm: Double,
    val targetWeightKg: Double
)

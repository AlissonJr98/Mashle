package com.mashle.app.domain.model

/**
 * Unidade de peso escolhida pelo usuário para exibição e digitação.
 * Internamente, o banco de dados SEMPRE armazena em quilogramas (KG) para evitar erros de arredondamento.
 */
enum class WeightUnit(val symbol: String) {
    KG("kg"),
    LB("lb")
}

/**
 * Unidade de comprimento (altura e medidas corporais).
 * Internamente, o banco de dados SEMPRE armazena em centímetros (CM).
 */
enum class LengthUnit(val symbol: String) {
    CM("cm"),
    IN("in")
}

/**
 * Sexo informado no onboarding (usado apenas no perfil local do aparelho).
 */
enum class Sex(val labelPtBr: String) {
    FEMALE("Feminino"),
    MALE("Masculino"),
    OTHER("Outro / Prefiro não informar")
}

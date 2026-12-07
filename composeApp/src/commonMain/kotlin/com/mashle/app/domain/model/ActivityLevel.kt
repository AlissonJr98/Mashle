package com.mashle.app.domain.model

/**
 * Nível de atividade física semanal usado para estimar gasto calórico diário (TDEE)
 * e meta educativa de ingestão de proteínas.
 */
enum class ActivityLevel(
    val labelPtBr: String,
    val shortLabelPtBr: String,
    val descriptionPtBr: String,
    val tdeeMultiplier: Double,
    val proteinGramsPerKg: Double
) {
    SEDENTARY(
        labelPtBr = "Sedentário",
        shortLabelPtBr = "Sedentário",
        descriptionPtBr = "Pouco ou nenhum exercício semanal",
        tdeeMultiplier = 1.2,
        proteinGramsPerKg = 1.4
    ),
    LIGHT(
        labelPtBr = "Leve",
        shortLabelPtBr = "Leve (1–3x)",
        descriptionPtBr = "Exercício leve 1 a 3 dias/semana",
        tdeeMultiplier = 1.375,
        proteinGramsPerKg = 1.6
    ),
    MODERATE(
        labelPtBr = "Moderado",
        shortLabelPtBr = "Moderado (3–5x)",
        descriptionPtBr = "Treino moderado 3 a 5 dias/semana",
        tdeeMultiplier = 1.55,
        proteinGramsPerKg = 1.8
    ),
    ACTIVE(
        labelPtBr = "Ativo",
        shortLabelPtBr = "Ativo (6–7x)",
        descriptionPtBr = "Treino frequente 6 a 7 dias/semana",
        tdeeMultiplier = 1.725,
        proteinGramsPerKg = 2.0
    ),
    VERY_ACTIVE(
        labelPtBr = "Muito ativo",
        shortLabelPtBr = "Intenso",
        descriptionPtBr = "Treinos intensos ou rotina física pesada",
        tdeeMultiplier = 1.9,
        proteinGramsPerKg = 2.1
    )
}

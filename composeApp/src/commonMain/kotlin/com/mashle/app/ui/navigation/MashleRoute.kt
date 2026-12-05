package com.mashle.app.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Rotas tipadas de navegação do aplicativo Mashle.
 *
 * Usar @Serializable com Navigation Compose evita erros de digitação em nomes de rotas
 * (não precisamos escrever textos soltos como "home" ou "add_weight/12").
 */
sealed interface MashleRoute {

    /** Tela obrigatória de login / criação de conta (E-mail ou Google). */
    @Serializable
    data object Auth : MashleRoute

    /** Primeiro acesso (cadastro de perfil e meta). */
    @Serializable
    data object Onboarding : MashleRoute

    /** Tela inicial com peso atual, IMC, progresso e gráfico. */
    @Serializable
    data object Home : MashleRoute

    /** Histórico de registros de peso e medidas. */
    @Serializable
    data object History : MashleRoute

    /** Amigos, convites e feed de conquistas com reações. */
    @Serializable
    data object Friends : MashleRoute

    /** Perfil social (@usuario), controles de privacidade e conquistas. */
    @Serializable
    data object Profile : MashleRoute

    /** Configurações de unidades, tema, meta e limpeza de dados. */
    @Serializable
    data object Settings : MashleRoute

    /**
     * Tela de registrar ou editar peso.
     * Se entryId for null, estamos criando um novo registro; se tiver número, estamos editando.
     */
    @Serializable
    data class AddWeight(val entryId: Long? = null) : MashleRoute

    /**
     * Tela de registrar ou editar medidas corporais.
     * Se entryId for null, estamos criando um novo registro; se tiver número, estamos editando.
     */
    @Serializable
    data class AddMeasurement(val entryId: Long? = null) : MashleRoute

    /** Galeria 100% local e privada de fotos de progresso + comparador Antes × Depois. */
    @Serializable
    data object ProgressPhotos : MashleRoute
}

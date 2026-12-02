package com.mashle.app.di

import com.mashle.app.ui.theme.ThemeViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Módulo principal do Koin (Injeção de Dependências).
 *
 * Em vez de cada tela criar manualmente seus ViewModels e Repositórios,
 * declaramos aqui como cada peça é construída e o Koin entrega automaticamente.
 * Nas próximas etapas adicionaremos o banco de dados, repositórios e novos ViewModels aqui.
 */
val appModule = module {
    viewModelOf(::ThemeViewModel)
}

package com.mashle.app.data.local

import app.cash.sqldelight.db.SqlDriver

/**
 * Fábrica multiplataforma responsável por abrir o driver do banco SQLite local.
 *
 * Usar uma interface aqui permite que, na Etapa 9, ativemos a criptografia
 * com SQLCipher + Android Keystore apenas no androidMain, sem alterar nenhuma
 * tela, ViewModel ou repositório.
 */
interface DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

internal const val DATABASE_NAME = "mashle.db"

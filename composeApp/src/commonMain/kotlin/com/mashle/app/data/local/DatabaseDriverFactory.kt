package com.mashle.app.data.local

import app.cash.sqldelight.db.SqlDriver

/**
 * Fábrica multiplataforma responsável por abrir o driver do banco SQLite local.
 *
 * No Android, utiliza SQLCipher + Android Keystore para criptografar 100% do arquivo.
 * No iOS, já está estruturada para usar o driver nativo (com criptografia iOS no futuro).
 */
interface DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}

internal const val LEGACY_PLAIN_DATABASE_NAME = "mashle.db"
internal const val ENCRYPTED_DATABASE_NAME = "mashle_encrypted.db"

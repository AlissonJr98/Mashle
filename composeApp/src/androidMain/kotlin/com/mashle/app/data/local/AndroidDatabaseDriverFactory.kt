package com.mashle.app.data.local

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * Implementação Android do driver do SQLDelight.
 * Na Etapa 9, vamos substituir a fábrica interna pelo SQLCipher + Android Keystore.
 */
class AndroidDatabaseDriverFactory(
    private val context: Context
) : DatabaseDriverFactory {

    override fun createDriver(): SqlDriver =
        AndroidSqliteDriver(
            schema = MashleDatabase.Schema,
            context = context,
            name = DATABASE_NAME
        )
}

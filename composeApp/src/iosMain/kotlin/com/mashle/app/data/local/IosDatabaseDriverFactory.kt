package com.mashle.app.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

/**
 * Implementação iOS já pronta para quando o app for compilado no macOS/Xcode.
 */
class IosDatabaseDriverFactory : DatabaseDriverFactory {

    override fun createDriver(): SqlDriver =
        NativeSqliteDriver(
            schema = MashleDatabase.Schema,
            name = ENCRYPTED_DATABASE_NAME
        )
}

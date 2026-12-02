package com.mashle.app.di

import android.content.Context
import com.mashle.app.data.local.AndroidDatabaseDriverFactory
import com.mashle.app.data.local.DatabaseDriverFactory
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import org.koin.core.module.Module
import org.koin.dsl.module

private const val PREFERENCES_FILE_NAME = "mashle_preferences"

/**
 * Dependências exclusivas do Android:
 * - Driver do SQLDelight usando ApplicationContext.
 * - SharedPreferences apenas para preferências simples (NÃO sensíveis).
 */
actual fun platformModule(): Module = module {
    single<DatabaseDriverFactory> {
        AndroidDatabaseDriverFactory(context = get())
    }

    single<Settings> {
        val context: Context = get()
        val sharedPreferences = context.getSharedPreferences(
            PREFERENCES_FILE_NAME,
            Context.MODE_PRIVATE
        )
        SharedPreferencesSettings(sharedPreferences)
    }
}

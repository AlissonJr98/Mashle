package com.mashle.app.di

import com.mashle.app.data.local.DatabaseDriverFactory
import com.mashle.app.data.local.IosDatabaseDriverFactory
import com.mashle.app.data.repository.IosAuthRepository
import com.mashle.app.data.repository.IosCloudSyncRepository
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.CloudSyncRepository
import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

/**
 * Dependências exclusivas do iOS já estruturadas para uso futuro.
 */
actual fun platformModule(): Module = module {
    single<DatabaseDriverFactory> {
        IosDatabaseDriverFactory()
    }

    single<Settings> {
        NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults)
    }

    single<AuthRepository> {
        IosAuthRepository()
    }

    single<CloudSyncRepository> {
        IosCloudSyncRepository()
    }
}

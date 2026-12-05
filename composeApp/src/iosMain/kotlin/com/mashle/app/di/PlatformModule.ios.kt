package com.mashle.app.di

import com.mashle.app.data.local.DatabaseDriverFactory
import com.mashle.app.data.local.IosDatabaseDriverFactory
import com.mashle.app.data.repository.IosAuthRepository
import com.mashle.app.data.repository.IosCloudSyncRepository
import com.mashle.app.data.repository.IosFriendsRepository
import com.mashle.app.data.repository.IosProgressPhotoRepository
import com.mashle.app.data.repository.IosSocialProfileRepository
import com.mashle.app.domain.export.ReportExporter
import com.mashle.app.domain.export.ShareCardExporter
import com.mashle.app.domain.reminder.ReminderScheduler
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.FriendsRepository
import com.mashle.app.domain.repository.ProgressPhotoRepository
import com.mashle.app.domain.repository.SocialProfileRepository
import com.mashle.app.domain.widget.WidgetUpdater
import com.mashle.app.export.IosReportExporter
import com.mashle.app.export.IosShareCardExporter
import com.mashle.app.reminder.IosReminderScheduler
import com.mashle.app.widget.IosWidgetUpdater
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

    single<SocialProfileRepository> {
        IosSocialProfileRepository()
    }

    single<FriendsRepository> {
        IosFriendsRepository()
    }

    single<CloudSyncRepository> {
        IosCloudSyncRepository()
    }

    single<ReportExporter> {
        IosReportExporter()
    }

    single<ShareCardExporter> {
        IosShareCardExporter()
    }

    single<ReminderScheduler> {
        IosReminderScheduler()
    }

    single<WidgetUpdater> {
        IosWidgetUpdater()
    }

    single<ProgressPhotoRepository> {
        IosProgressPhotoRepository()
    }
}

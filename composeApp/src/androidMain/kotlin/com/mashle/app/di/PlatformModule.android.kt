package com.mashle.app.di

import android.content.Context
import com.mashle.app.data.local.AndroidDatabaseDriverFactory
import com.mashle.app.data.local.DatabaseDriverFactory
import com.mashle.app.data.repository.FirebaseAuthRepository
import com.mashle.app.data.repository.FirestoreCloudSyncRepository
import com.mashle.app.data.repository.FirestoreFriendsRepository
import com.mashle.app.data.repository.FirestoreSocialProfileRepository
import com.mashle.app.data.repository.LocalProgressPhotoRepository
import com.mashle.app.domain.export.ReportExporter
import com.mashle.app.domain.export.ShareCardExporter
import com.mashle.app.domain.reminder.ReminderScheduler
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.FriendsRepository
import com.mashle.app.domain.repository.ProgressPhotoRepository
import com.mashle.app.domain.repository.SocialProfileRepository
import com.mashle.app.domain.widget.WidgetUpdater
import com.mashle.app.export.AndroidReportExporter
import com.mashle.app.export.AndroidShareCardExporter
import com.mashle.app.reminder.AndroidReminderScheduler
import com.mashle.app.widget.AndroidWidgetUpdater
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import org.koin.core.module.Module
import org.koin.dsl.module

private const val PREFERENCES_FILE_NAME = "mashle_preferences"

/**
 * Dependências exclusivas do Android:
 * - Driver do SQLDelight com SQLCipher + Keystore.
 * - SharedPreferences apenas para preferências simples (NÃO sensíveis).
 * - Firebase Authentication para login com E-mail e Google.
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

    single<AuthRepository> {
        FirebaseAuthRepository()
    }

    single<SocialProfileRepository> {
        FirestoreSocialProfileRepository(authRepository = get())
    }

    single<FriendsRepository> {
        FirestoreFriendsRepository(
            authRepository = get(),
            socialProfileRepository = get()
        )
    }

    single<CloudSyncRepository> {
        FirestoreCloudSyncRepository(
            authRepository = get(),
            userProfileRepository = get(),
            weightRepository = get(),
            measurementRepository = get(),
            preferencesRepository = get(),
            socialProfileRepository = get(),
            friendsRepository = get()
        )
    }

    single<ReportExporter> {
        AndroidReportExporter(context = get())
    }

    single<ShareCardExporter> {
        AndroidShareCardExporter(context = get())
    }

    single<ReminderScheduler> {
        AndroidReminderScheduler(context = get())
    }

    single<WidgetUpdater> {
        AndroidWidgetUpdater(context = get())
    }

    single<ProgressPhotoRepository> {
        LocalProgressPhotoRepository(context = get())
    }
}

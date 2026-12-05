package com.mashle.app.di

import com.mashle.app.data.local.DatabaseDriverFactory
import com.mashle.app.data.local.MashleDatabase
import com.mashle.app.data.repository.MultiplatformPreferencesRepository
import com.mashle.app.data.repository.SqlDelightMeasurementRepository
import com.mashle.app.data.repository.SqlDelightUserProfileRepository
import com.mashle.app.data.repository.SqlDelightWeightRepository
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.ui.auth.AuthViewModel
import com.mashle.app.ui.engagement.EngagementViewModel
import com.mashle.app.ui.friends.FriendsViewModel
import com.mashle.app.ui.history.HistoryViewModel
import com.mashle.app.ui.home.HomeViewModel
import com.mashle.app.ui.measurement.MeasurementEntryViewModel
import com.mashle.app.ui.onboarding.OnboardingViewModel
import com.mashle.app.ui.photos.ProgressPhotosViewModel
import com.mashle.app.ui.profile.ProfileViewModel
import com.mashle.app.ui.settings.SettingsViewModel
import com.mashle.app.ui.theme.ThemeViewModel
import com.mashle.app.ui.weight.WeightEntryViewModel
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/**
 * Módulo compartilhado do Koin (Injeção de Dependências).
 */
val appModule = module {
    // Banco de dados local (instância única compartilhada por todo o app)
    single<MashleDatabase> {
        val driverFactory: DatabaseDriverFactory = get()
        MashleDatabase(driverFactory.createDriver())
    }

    // Repositórios (sempre expostos pela interface do domain!)
    single<PreferencesRepository> { MultiplatformPreferencesRepository(settings = get()) }
    single<UserProfileRepository> { SqlDelightUserProfileRepository(database = get()) }
    single<WeightRepository> { SqlDelightWeightRepository(database = get()) }
    single<MeasurementRepository> { SqlDelightMeasurementRepository(database = get()) }

    // ViewModels
    viewModelOf(::ThemeViewModel)
    viewModelOf(::EngagementViewModel)
    viewModelOf(::AuthViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::HistoryViewModel)
    viewModelOf(::FriendsViewModel)
    viewModelOf(::ProfileViewModel)
    viewModelOf(::ProgressPhotosViewModel)
    viewModelOf(::SettingsViewModel)
    viewModel { params ->
        WeightEntryViewModel(
            entryId = params.getOrNull(),
            weightRepository = get(),
            preferencesRepository = get(),
            cloudSyncRepository = get()
        )
    }
    viewModel { params ->
        MeasurementEntryViewModel(
            entryId = params.getOrNull(),
            measurementRepository = get(),
            preferencesRepository = get(),
            cloudSyncRepository = get()
        )
    }
}

/**
 * Inicializa o Koin uma única vez na abertura do aplicativo (Android ou iOS).
 */
fun initKoin(appDeclaration: KoinAppDeclaration = {}): KoinApplication =
    startKoin {
        appDeclaration()
        modules(platformModule(), appModule)
    }

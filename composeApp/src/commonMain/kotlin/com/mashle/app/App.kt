package com.mashle.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.export.CsvFilePickerController
import com.mashle.app.domain.export.UnavailableCsvFilePickerController
import com.mashle.app.domain.health.HealthConnectController
import com.mashle.app.domain.health.UnavailableHealthConnectController
import com.mashle.app.domain.media.PhotoPickerController
import com.mashle.app.domain.media.UnavailablePhotoPickerController
import com.mashle.app.domain.reminder.GrantedNotificationPermissionController
import com.mashle.app.domain.reminder.NotificationPermissionController
import com.mashle.app.domain.security.BiometricAuthController
import com.mashle.app.domain.security.GoogleSignInController
import com.mashle.app.domain.security.UnavailableBiometricAuthController
import com.mashle.app.domain.security.UnavailableGoogleSignInController
import com.mashle.app.ui.components.ConfettiCelebrationOverlay
import com.mashle.app.ui.engagement.EngagementViewModel
import com.mashle.app.ui.navigation.MashleNavHost
import com.mashle.app.ui.navigation.MashleRoute
import com.mashle.app.ui.security.AppLockScreen
import com.mashle.app.ui.theme.MashleTheme
import com.mashle.app.ui.theme.ThemeViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Ponto de entrada visual compartilhado do aplicativo Mashle.
 *
 * Login obrigatório + overlay global de comemoração com confete + badges sociais.
 */
@Composable
fun App(
    themeViewModel: ThemeViewModel = koinViewModel(),
    engagementViewModel: EngagementViewModel = koinViewModel(),
    biometricAuthController: BiometricAuthController = UnavailableBiometricAuthController,
    googleSignInController: GoogleSignInController = UnavailableGoogleSignInController,
    notificationPermissionController: NotificationPermissionController = GrantedNotificationPermissionController,
    csvFilePickerController: CsvFilePickerController = UnavailableCsvFilePickerController,
    photoPickerController: PhotoPickerController = UnavailablePhotoPickerController,
    healthConnectController: HealthConnectController = UnavailableHealthConnectController,
    openAddWeightTrigger: Int = 0,
    openAddMeasurementTrigger: Int = 0,
    isLocked: Boolean = false,
    lockErrorMessage: String? = null,
    onUnlockClick: () -> Unit = {},
    overlay: @Composable () -> Unit = {}
) {
    val preferences by themeViewModel.preferences.collectAsStateWithLifecycle()
    val currentUser by themeViewModel.currentUser.collectAsStateWithLifecycle()
    val pendingFriendRequestsCount by engagementViewModel.pendingIncomingRequestsCount.collectAsStateWithLifecycle()
    val celebratingAchievement by engagementViewModel.celebratingAchievement.collectAsStateWithLifecycle()

    val initialRoute = remember {
        when {
            currentUser == null -> MashleRoute.Auth
            !preferences.onboardingCompleted -> MashleRoute.Onboarding
            else -> MashleRoute.Home
        }
    }

    MashleTheme(themeMode = preferences.themeMode) {
        if (isLocked && currentUser != null) {
            AppLockScreen(
                errorMessage = lockErrorMessage,
                onUnlockClick = onUnlockClick
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                MashleNavHost(
                    startDestination = initialRoute,
                    onboardingCompleted = preferences.onboardingCompleted,
                    pendingFriendRequestsCount = pendingFriendRequestsCount,
                    openAddWeightTrigger = if (currentUser != null && preferences.onboardingCompleted) openAddWeightTrigger else 0,
                    openAddMeasurementTrigger = if (currentUser != null && preferences.onboardingCompleted) openAddMeasurementTrigger else 0,
                    biometricAuthController = biometricAuthController,
                    googleSignInController = googleSignInController,
                    notificationPermissionController = notificationPermissionController,
                    csvFilePickerController = csvFilePickerController,
                    photoPickerController = photoPickerController,
                    healthConnectController = healthConnectController
                )
                ConfettiCelebrationOverlay(
                    achievement = celebratingAchievement,
                    onDismiss = engagementViewModel::onDismissCelebration
                )
                overlay()
            }
        }
    }
}

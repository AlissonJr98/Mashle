package com.mashle.app.android

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.mashle.app.App
import com.mashle.app.android.export.AndroidCsvFilePickerController
import com.mashle.app.android.health.AndroidHealthConnectController
import com.mashle.app.android.media.AndroidPhotoPickerController
import com.mashle.app.android.reminder.AndroidNotificationPermissionController
import com.mashle.app.android.security.AndroidBiometricAuthController
import com.mashle.app.android.security.AndroidGoogleSignInController
import com.mashle.app.android.update.DebugUpdateDialog
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.util.DateTimeUtils
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Tela principal do Android (porta de entrada do aplicativo).
 *
 * Responsabilidades desta camada:
 * 1) Conectar BiometricPrompt nativo e travamento automático ao ir para segundo plano.
 * 2) Conectar AndroidX Credential Manager para Login com Google.
 * 3) Ativar FLAG_SECURE quando o bloqueio biométrico está habilitado.
 */
class MainActivity : AppCompatActivity() {

    private val preferencesRepository: PreferencesRepository by inject()
    private val authRepository: AuthRepository by inject()
    private val cloudSyncRepository: CloudSyncRepository by inject()
    private lateinit var biometricController: AndroidBiometricAuthController
    private lateinit var googleSignInController: AndroidGoogleSignInController
    private lateinit var notificationPermissionController: AndroidNotificationPermissionController
    private lateinit var csvFilePickerController: AndroidCsvFilePickerController
    private lateinit var photoPickerController: AndroidPhotoPickerController
    private lateinit var healthConnectController: AndroidHealthConnectController

    private var isAppLocked by mutableStateOf(false)
    private var lockErrorMessage by mutableStateOf<String?>(null)
    private var openAddWeightTrigger by mutableIntStateOf(0)
    private var openAddMeasurementTrigger by mutableIntStateOf(0)
    private var isPromptInFlight = false
    private var biometricLockEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleShortcutOrWidgetIntent(intent)

        biometricController = AndroidBiometricAuthController(this)
        googleSignInController = AndroidGoogleSignInController(this)
        notificationPermissionController = AndroidNotificationPermissionController(this)
        csvFilePickerController = AndroidCsvFilePickerController(this)
        photoPickerController = AndroidPhotoPickerController(this)
        healthConnectController = AndroidHealthConnectController(this)
        biometricLockEnabled = preferencesRepository.getPreferences().biometricLockEnabled
        applyWindowSecurityFlag(biometricLockEnabled)

        val wasAlreadyUnlocked = savedInstanceState?.getBoolean(KEY_UNLOCKED, false) == true
        if (biometricLockEnabled && authRepository.getCurrentUser() != null && !wasAlreadyUnlocked) {
            isAppLocked = true
        }

        lifecycleScope.launch {
            preferencesRepository.observePreferences().collect { prefs ->
                biometricLockEnabled = prefs.biometricLockEnabled
                applyWindowSecurityFlag(prefs.biometricLockEnabled)
                if (!prefs.biometricLockEnabled) {
                    isAppLocked = false
                    lockErrorMessage = null
                }
            }
        }

        setContent {
            App(
                biometricAuthController = biometricController,
                googleSignInController = googleSignInController,
                notificationPermissionController = notificationPermissionController,
                csvFilePickerController = csvFilePickerController,
                photoPickerController = photoPickerController,
                healthConnectController = healthConnectController,
                openAddWeightTrigger = openAddWeightTrigger,
                openAddMeasurementTrigger = openAddMeasurementTrigger,
                isLocked = isAppLocked,
                lockErrorMessage = lockErrorMessage,
                onUnlockClick = { triggerBiometricUnlock() },
                overlay = { DebugUpdateDialog() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutOrWidgetIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        val isLoggedIn = authRepository.getCurrentUser() != null
        if (isAppLocked && isLoggedIn && !isPromptInFlight) {
            triggerBiometricUnlock()
        }
        // Sincronização automática sempre que o app volta para primeiro plano (com proteção contra excesso)
        if (isLoggedIn) {
            lifecycleScope.launch {
                cloudSyncRepository.syncAllIfStale()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (biometricLockEnabled && authRepository.getCurrentUser() != null && !isChangingConfigurations) {
            isAppLocked = true
            lockErrorMessage = null
            isPromptInFlight = false
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_UNLOCKED, !isAppLocked)
    }

    private fun triggerBiometricUnlock() {
        if (isPromptInFlight) return
        isPromptInFlight = true
        lockErrorMessage = null

        biometricController.authenticate(
            title = "Desbloquear Mashle",
            subtitle = "Confirme sua identidade para acessar seus registros",
            onSuccess = {
                isPromptInFlight = false
                isAppLocked = false
                lockErrorMessage = null
            },
            onError = { message ->
                isPromptInFlight = false
                lockErrorMessage = message
            }
        )
    }

    private fun applyWindowSecurityFlag(secure: Boolean) {
        if (secure) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun handleShortcutOrWidgetIntent(intent: Intent?) {
        if (intent == null) return
        when {
            shouldOpenAddWeight(intent) -> openAddWeightTrigger++
            intent.action == ACTION_SHORTCUT_ADD_MEASUREMENT -> openAddMeasurementTrigger++
            intent.action == ACTION_SHORTCUT_ADD_WATER -> {
                if (authRepository.getCurrentUser() != null) {
                    val nowMillis = DateTimeUtils.nowEpochMillis()
                    val todayBr = DateTimeUtils.formatDateBr(nowMillis)
                    preferencesRepository.addWaterIntakeMl(250, todayBr)
                    val total = preferencesRepository.getPreferences().waterIntakeMl
                    Toast.makeText(
                        this,
                        "+250 ml registrados! Total de hoje: $total ml",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun shouldOpenAddWeight(intent: Intent?): Boolean =
        intent?.getBooleanExtra(EXTRA_OPEN_ADD_WEIGHT, false) == true ||
            intent?.action == ACTION_WIDGET_ADD_WEIGHT ||
            intent?.action == ACTION_SHORTCUT_ADD_WEIGHT

    companion object {
        const val ACTION_WIDGET_ADD_WEIGHT = "com.mashle.app.action.WIDGET_ADD_WEIGHT"
        const val ACTION_SHORTCUT_ADD_WEIGHT = "com.mashle.app.action.SHORTCUT_ADD_WEIGHT"
        const val ACTION_SHORTCUT_ADD_MEASUREMENT = "com.mashle.app.action.SHORTCUT_ADD_MEASUREMENT"
        const val ACTION_SHORTCUT_ADD_WATER = "com.mashle.app.action.SHORTCUT_ADD_WATER"
        const val EXTRA_OPEN_ADD_WEIGHT = "extra_open_add_weight"
        private const val KEY_UNLOCKED = "mashle_session_unlocked"
    }
}

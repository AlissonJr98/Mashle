package com.mashle.app.android

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.mashle.app.App
import com.mashle.app.android.security.AndroidBiometricAuthController
import com.mashle.app.android.update.DebugUpdateDialog
import com.mashle.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Tela principal do Android (porta de entrada do aplicativo).
 *
 * Responsabilidades de segurança nesta camada:
 * 1) Bloqueia o app automaticamente ao abrir e ao ir para segundo plano quando o bloqueio
 *    por biometria/PIN está ativo nas configurações.
 * 2) Ativa FLAG_SECURE enquanto o bloqueio está habilitado, impedindo que a tela de apps
 *    recentes exiba seus dados de peso/medidas em miniatura.
 */
class MainActivity : AppCompatActivity() {

    private val preferencesRepository: PreferencesRepository by inject()
    private lateinit var biometricController: AndroidBiometricAuthController

    private var isAppLocked by mutableStateOf(false)
    private var lockErrorMessage by mutableStateOf<String?>(null)
    private var isPromptInFlight = false
    private var biometricLockEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        biometricController = AndroidBiometricAuthController(this)
        biometricLockEnabled = preferencesRepository.getPreferences().biometricLockEnabled
        applyWindowSecurityFlag(biometricLockEnabled)

        // Se o bloqueio já estiver ativo, começa travado (exceto em rotação de tela já desbloqueada)
        val wasAlreadyUnlocked = savedInstanceState?.getBoolean(KEY_UNLOCKED, false) == true
        if (biometricLockEnabled && !wasAlreadyUnlocked) {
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
                isLocked = isAppLocked,
                lockErrorMessage = lockErrorMessage,
                onUnlockClick = { triggerBiometricUnlock() },
                overlay = { DebugUpdateDialog() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (isAppLocked && !isPromptInFlight) {
            triggerBiometricUnlock()
        }
    }

    override fun onStop() {
        super.onStop()
        // Trava automaticamente ao enviar o app para segundo plano (sem travar ao girar a tela)
        if (biometricLockEnabled && !isChangingConfigurations) {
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

    private companion object {
        const val KEY_UNLOCKED = "mashle_session_unlocked"
    }
}

package com.mashle.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.AuthResult
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.security.GoogleSignInController
import com.mashle.app.domain.security.GoogleSignInOutcome
import com.mashle.app.domain.util.InputValidator
import com.mashle.app.domain.util.ValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    SIGN_UP
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val nameInput: String = "",
    val emailInput: String = "",
    val passwordInput: String = "",
    val confirmPasswordInput: String = "",
    val isPasswordVisible: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val generalError: String? = null,
    val infoMessage: String? = null,
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false
)

/**
 * ViewModel da tela de Login e Cadastro (E-mail/Senha e Google via Firebase Auth).
 */
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onModeChange(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                nameError = null,
                emailError = null,
                passwordError = null,
                confirmPasswordError = null,
                generalError = null,
                infoMessage = null
            )
        }
    }

    fun onNameChange(value: String) {
        if (value.length <= 60) {
            _uiState.update { it.copy(nameInput = value, nameError = null, generalError = null) }
        }
    }

    fun onEmailChange(value: String) {
        if (value.length <= 120) {
            _uiState.update {
                it.copy(emailInput = value, emailError = null, generalError = null, infoMessage = null)
            }
        }
    }

    fun onPasswordChange(value: String) {
        if (value.length <= 128) {
            _uiState.update { it.copy(passwordInput = value, passwordError = null, generalError = null) }
        }
    }

    fun onConfirmPasswordChange(value: String) {
        if (value.length <= 128) {
            _uiState.update {
                it.copy(confirmPasswordInput = value, confirmPasswordError = null, generalError = null)
            }
        }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onSubmitEmailAuth() {
        val state = _uiState.value
        if (state.isLoading) return

        val emailResult = InputValidator.validateEmail(state.emailInput)
        val passwordResult = InputValidator.validatePassword(state.passwordInput)

        val nameResult = if (state.mode == AuthMode.SIGN_UP) {
            InputValidator.validateName(state.nameInput)
        } else {
            null
        }
        val confirmResult = if (state.mode == AuthMode.SIGN_UP) {
            InputValidator.validateConfirmPassword(state.passwordInput, state.confirmPasswordInput)
        } else {
            null
        }

        val nameError = (nameResult as? ValidationResult.Invalid)?.errorMessage
        val emailError = (emailResult as? ValidationResult.Invalid)?.errorMessage
        val passwordError = (passwordResult as? ValidationResult.Invalid)?.errorMessage
        val confirmError = (confirmResult as? ValidationResult.Invalid)?.errorMessage

        if (listOf(nameError, emailError, passwordError, confirmError).any { it != null }) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmError
                )
            }
            return
        }

        val validEmail = (emailResult as ValidationResult.Valid).value
        val validPassword = (passwordResult as ValidationResult.Valid).value

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null, infoMessage = null) }
            val result = when (state.mode) {
                AuthMode.SIGN_IN -> authRepository.signInWithEmail(validEmail, validPassword)
                AuthMode.SIGN_UP -> authRepository.signUpWithEmail(
                    name = (nameResult as ValidationResult.Valid).value,
                    email = validEmail,
                    password = validPassword
                )
            }
            handleAuthResult(result)
        }
    }

    fun onGoogleSignInClick(googleController: GoogleSignInController) {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null, infoMessage = null) }
            when (val outcome = googleController.requestGoogleIdToken()) {
                is GoogleSignInOutcome.Token -> {
                    val result = authRepository.signInWithGoogleIdToken(outcome.idToken)
                    handleAuthResult(result)
                }

                GoogleSignInOutcome.Cancelled -> {
                    _uiState.update { it.copy(isLoading = false) }
                }

                is GoogleSignInOutcome.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, generalError = outcome.message)
                    }
                }
            }
        }
    }

    fun onForgotPasswordClick() {
        val state = _uiState.value
        if (state.isLoading) return

        val emailResult = InputValidator.validateEmail(state.emailInput)
        if (emailResult is ValidationResult.Invalid) {
            _uiState.update {
                it.copy(emailError = "Digite seu e-mail acima para enviarmos o link de redefinição.")
            }
            return
        }

        val validEmail = (emailResult as ValidationResult.Valid).value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null, infoMessage = null) }
            when (val result = authRepository.sendPasswordReset(validEmail)) {
                AuthResult.EmailSent -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        infoMessage = "Enviamos um e-mail para redefinir sua senha. Confira também a caixa de spam."
                    )
                }

                is AuthResult.Error -> _uiState.update {
                    it.copy(isLoading = false, generalError = result.message)
                }

                is AuthResult.Success,
                AuthResult.AccountDeleted -> _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private suspend fun handleAuthResult(result: AuthResult) {
        when (result) {
            is AuthResult.Success -> {
                // Sincroniza e restaura automaticamente perfil, pesos e medidas salvos na nuvem
                cloudSyncRepository.syncAll()
                _uiState.update {
                    it.copy(isLoading = false, isAuthenticated = true)
                }
            }

            is AuthResult.Error -> _uiState.update {
                it.copy(isLoading = false, generalError = result.message)
            }

            AuthResult.EmailSent,
            AuthResult.AccountDeleted -> _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun isOnboardingCompleted(): Boolean =
        preferencesRepository.getPreferences().onboardingCompleted
}

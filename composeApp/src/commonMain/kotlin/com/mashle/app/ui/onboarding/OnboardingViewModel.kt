package com.mashle.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.UserProfile
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.repository.AuthRepository
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.util.InputValidator
import com.mashle.app.domain.util.ValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

data class OnboardingUiState(
    val name: String = "",
    val birthDate: String = "",
    val sex: Sex = Sex.OTHER,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val height: String = "",
    val targetWeight: String = "",
    val nameError: String? = null,
    val birthDateError: String? = null,
    val heightError: String? = null,
    val targetWeightError: String? = null,
    val generalError: String? = null,
    val isSaving: Boolean = false,
    val isCompleted: Boolean = false
)

/**
 * ViewModel da tela de Onboarding (primeiro acesso).
 *
 * Valida todos os campos antes de gravar no banco SQLDelight e salva
 * somente as unidades escolhidas nas preferências simples (multiplatform-settings).
 */
class OnboardingViewModel(
    private val userProfileRepository: UserProfileRepository,
    private val preferencesRepository: PreferencesRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(
            name = authRepository.getCurrentUser()?.displayName.orEmpty().take(60)
        )
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        if (value.length <= 60) {
            _uiState.update { it.copy(name = value, nameError = null, generalError = null) }
        }
    }

    fun onBirthDateChange(value: String) {
        val formatted = formatBirthDateInput(previous = _uiState.value.birthDate, incoming = value)
        _uiState.update { it.copy(birthDate = formatted, birthDateError = null, generalError = null) }
    }

    fun onSexChange(sex: Sex) {
        _uiState.update { it.copy(sex = sex) }
    }

    fun onWeightUnitChange(unit: WeightUnit) {
        _uiState.update { it.copy(weightUnit = unit, targetWeightError = null) }
    }

    fun onLengthUnitChange(unit: LengthUnit) {
        _uiState.update { it.copy(lengthUnit = unit, heightError = null) }
    }

    fun onHeightChange(value: String) {
        if (value.length <= 10) {
            _uiState.update { it.copy(height = value, heightError = null, generalError = null) }
        }
    }

    fun onTargetWeightChange(value: String) {
        if (value.length <= 10) {
            _uiState.update { it.copy(targetWeight = value, targetWeightError = null, generalError = null) }
        }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isSaving) return

        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val nameResult = InputValidator.validateName(state.name)
        val birthDateResult = InputValidator.validateBirthDate(state.birthDate, today)
        val heightResult = InputValidator.validateHeight(state.height, state.lengthUnit)
        val targetWeightResult = InputValidator.validateWeight(
            raw = state.targetWeight,
            unit = state.weightUnit,
            fieldLabel = "peso meta"
        )

        val nameError = (nameResult as? ValidationResult.Invalid)?.errorMessage
        val birthDateError = (birthDateResult as? ValidationResult.Invalid)?.errorMessage
        val heightError = (heightResult as? ValidationResult.Invalid)?.errorMessage
        val targetWeightError = (targetWeightResult as? ValidationResult.Invalid)?.errorMessage

        if (nameError != null || birthDateError != null || heightError != null || targetWeightError != null) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    birthDateError = birthDateError,
                    heightError = heightError,
                    targetWeightError = targetWeightError
                )
            }
            return
        }

        val profile = UserProfile(
            name = (nameResult as ValidationResult.Valid).value,
            birthDateIso = (birthDateResult as ValidationResult.Valid).value,
            sex = state.sex,
            heightCm = (heightResult as ValidationResult.Valid).value,
            targetWeightKg = (targetWeightResult as ValidationResult.Valid).value
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, generalError = null) }
            try {
                // Salva unidades (não sensíveis) nas preferências e perfil pessoal no banco SQLite
                preferencesRepository.setWeightUnit(state.weightUnit)
                preferencesRepository.setLengthUnit(state.lengthUnit)
                userProfileRepository.saveProfile(profile)
                preferencesRepository.setOnboardingCompleted(true)
                cloudSyncRepository.pushProfile(profile)
                _uiState.update { it.copy(isSaving = false, isCompleted = true) }
            } catch (_: Exception) {
                // Mensagem amigável sem expor detalhes internos nem logar dados sensíveis
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        generalError = "Não foi possível salvar seu perfil agora. Tente novamente."
                    )
                }
            }
        }
    }

    /**
     * Formata automaticamente a digitação de DD/MM/AAAA sem atrapalhar quando o usuário apaga texto.
     */
    private fun formatBirthDateInput(previous: String, incoming: String): String {
        val isDeleting = incoming.length < previous.length
        val digits = incoming.filter { it.isDigit() }.take(8)
        if (isDeleting && previous.endsWith("/") && incoming == previous.dropLast(1)) {
            return digits
        }
        return buildString {
            digits.forEachIndexed { index, ch ->
                append(ch)
                if ((index == 1 || index == 3) && index != digits.lastIndex) {
                    append('/')
                }
            }
        }
    }
}

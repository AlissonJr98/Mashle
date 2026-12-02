package com.mashle.app.ui.measurement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.InputValidator
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.domain.util.ValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MeasurementEntryUiState(
    val entryId: Long? = null,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val dateInput: String = "",
    val timeInput: String = "",
    val waistInput: String = "",
    val hipInput: String = "",
    val chestInput: String = "",
    val armInput: String = "",
    val thighInput: String = "",
    val neckInput: String = "",
    val dateTimeError: String? = null,
    val waistError: String? = null,
    val hipError: String? = null,
    val chestError: String? = null,
    val armError: String? = null,
    val thighError: String? = null,
    val neckError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
) {
    val isEditing: Boolean get() = entryId != null
}

/**
 * ViewModel para registrar ou editar medidas corporais:
 * cintura, quadril, peito, braço, coxa e pescoço.
 *
 * Cada campo é opcional, mas pelo menos uma medida precisa ser preenchida.
 * Todos os valores são convertidos e salvos sempre em centímetros (cm) no banco local.
 */
class MeasurementEntryViewModel(
    private val entryId: Long?,
    private val measurementRepository: MeasurementRepository,
    private val preferencesRepository: PreferencesRepository,
    private val cloudSyncRepository: CloudSyncRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<MeasurementEntryUiState> = _uiState.asStateFlow()

    init {
        if (entryId != null) {
            loadExistingEntry(entryId)
        }
    }

    private fun createInitialState(): MeasurementEntryUiState {
        val now = DateTimeUtils.nowEpochMillis()
        val unit = preferencesRepository.getPreferences().lengthUnit
        return MeasurementEntryUiState(
            entryId = entryId,
            lengthUnit = unit,
            dateInput = DateTimeUtils.formatDateBr(now),
            timeInput = DateTimeUtils.formatTimeBr(now),
            isLoading = entryId != null
        )
    }

    private fun loadExistingEntry(id: Long) {
        viewModelScope.launch {
            val unit = preferencesRepository.getPreferences().lengthUnit
            val existing = measurementRepository.getById(id)
            if (existing == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        generalError = "Registro de medidas não encontrado."
                    )
                }
            } else {
                fun Double?.toDisplayString(): String =
                    this?.let { cm ->
                        UnitConverter.formatDecimal(UnitConverter.toDisplayLength(cm, unit), 1)
                    }.orEmpty()

                _uiState.update {
                    it.copy(
                        lengthUnit = unit,
                        dateInput = DateTimeUtils.formatDateBr(existing.recordedAtEpochMillis),
                        timeInput = DateTimeUtils.formatTimeBr(existing.recordedAtEpochMillis),
                        waistInput = existing.waistCm.toDisplayString(),
                        hipInput = existing.hipCm.toDisplayString(),
                        chestInput = existing.chestCm.toDisplayString(),
                        armInput = existing.armCm.toDisplayString(),
                        thighInput = existing.thighCm.toDisplayString(),
                        neckInput = existing.neckCm.toDisplayString(),
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onDateChange(value: String) {
        val formatted = DateTimeUtils.formatDateTyping(_uiState.value.dateInput, value)
        _uiState.update { it.copy(dateInput = formatted, dateTimeError = null, generalError = null) }
    }

    fun onTimeChange(value: String) {
        val formatted = DateTimeUtils.formatTimeTyping(_uiState.value.timeInput, value)
        _uiState.update { it.copy(timeInput = formatted, dateTimeError = null, generalError = null) }
    }

    fun onUseNowClick() {
        val now = DateTimeUtils.nowEpochMillis()
        _uiState.update {
            it.copy(
                dateInput = DateTimeUtils.formatDateBr(now),
                timeInput = DateTimeUtils.formatTimeBr(now),
                dateTimeError = null
            )
        }
    }

    fun onWaistChange(value: String) = updateMeasure(value) { copy(waistInput = it, waistError = null) }
    fun onHipChange(value: String) = updateMeasure(value) { copy(hipInput = it, hipError = null) }
    fun onChestChange(value: String) = updateMeasure(value) { copy(chestInput = it, chestError = null) }
    fun onArmChange(value: String) = updateMeasure(value) { copy(armInput = it, armError = null) }
    fun onThighChange(value: String) = updateMeasure(value) { copy(thighInput = it, thighError = null) }
    fun onNeckChange(value: String) = updateMeasure(value) { copy(neckInput = it, neckError = null) }

    private inline fun updateMeasure(
        value: String,
        crossinline reducer: MeasurementEntryUiState.(String) -> MeasurementEntryUiState
    ) {
        if (value.length <= 10) {
            _uiState.update { it.reducer(value).copy(generalError = null) }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return

        val dateTimeResult = DateTimeUtils.parseDateTimeBr(state.dateInput, state.timeInput)
        val waistResult = InputValidator.validateOptionalMeasurement(state.waistInput, state.lengthUnit, "Cintura")
        val hipResult = InputValidator.validateOptionalMeasurement(state.hipInput, state.lengthUnit, "Quadril")
        val chestResult = InputValidator.validateOptionalMeasurement(state.chestInput, state.lengthUnit, "Peito")
        val armResult = InputValidator.validateOptionalMeasurement(state.armInput, state.lengthUnit, "Braço")
        val thighResult = InputValidator.validateOptionalMeasurement(state.thighInput, state.lengthUnit, "Coxa")
        val neckResult = InputValidator.validateOptionalMeasurement(state.neckInput, state.lengthUnit, "Pescoço")

        val dateTimeError = (dateTimeResult as? ValidationResult.Invalid)?.errorMessage
        val waistError = (waistResult as? ValidationResult.Invalid)?.errorMessage
        val hipError = (hipResult as? ValidationResult.Invalid)?.errorMessage
        val chestError = (chestResult as? ValidationResult.Invalid)?.errorMessage
        val armError = (armResult as? ValidationResult.Invalid)?.errorMessage
        val thighError = (thighResult as? ValidationResult.Invalid)?.errorMessage
        val neckError = (neckResult as? ValidationResult.Invalid)?.errorMessage

        if (listOf(dateTimeError, waistError, hipError, chestError, armError, thighError, neckError).any { it != null }) {
            _uiState.update {
                it.copy(
                    dateTimeError = dateTimeError,
                    waistError = waistError,
                    hipError = hipError,
                    chestError = chestError,
                    armError = armError,
                    thighError = thighError,
                    neckError = neckError
                )
            }
            return
        }

        val entry = MeasurementEntry(
            id = state.entryId ?: 0L,
            recordedAtEpochMillis = (dateTimeResult as ValidationResult.Valid).value,
            waistCm = (waistResult as ValidationResult.Valid).value,
            hipCm = (hipResult as ValidationResult.Valid).value,
            chestCm = (chestResult as ValidationResult.Valid).value,
            armCm = (armResult as ValidationResult.Valid).value,
            thighCm = (thighResult as ValidationResult.Valid).value,
            neckCm = (neckResult as ValidationResult.Valid).value
        )

        if (!entry.hasAnyMeasurement()) {
            _uiState.update {
                it.copy(generalError = "Preencha pelo menos uma medida antes de salvar.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, generalError = null) }
            try {
                val savedEntry = if (state.isEditing) {
                    measurementRepository.update(entry)
                    entry
                } else {
                    val insertedId = measurementRepository.insert(entry)
                    entry.copy(id = insertedId)
                }
                cloudSyncRepository.pushMeasurement(savedEntry)
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        generalError = "Não foi possível salvar as medidas agora. Tente novamente."
                    )
                }
            }
        }
    }
}

package com.mashle.app.ui.weight

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.InputValidator
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.domain.util.ValidationResult
import com.mashle.app.domain.util.WeightContextTags
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WeightEntryUiState(
    val entryId: Long? = null,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val weightInput: String = "",
    val dateInput: String = "",
    val timeInput: String = "",
    val selectedTags: Set<String> = emptySet(),
    val noteInput: String = "",
    val weightError: String? = null,
    val dateTimeError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false
) {
    val isEditing: Boolean get() = entryId != null
}

/**
 * ViewModel para registrar ou editar um lançamento de peso corporal.
 *
 * Aceita digitação na unidade escolhida (kg ou lb), valida tudo com segurança
 * e grava sempre em kg no banco SQLDelight.
 */
class WeightEntryViewModel(
    private val entryId: Long?,
    private val weightRepository: WeightRepository,
    private val preferencesRepository: PreferencesRepository,
    private val cloudSyncRepository: CloudSyncRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<WeightEntryUiState> = _uiState.asStateFlow()

    init {
        if (entryId != null) {
            loadExistingEntry(entryId)
        }
    }

    private fun createInitialState(): WeightEntryUiState {
        val now = DateTimeUtils.nowEpochMillis()
        val unit = preferencesRepository.getPreferences().weightUnit
        return WeightEntryUiState(
            entryId = entryId,
            weightUnit = unit,
            dateInput = DateTimeUtils.formatDateBr(now),
            timeInput = DateTimeUtils.formatTimeBr(now),
            isLoading = entryId != null
        )
    }

    private fun loadExistingEntry(id: Long) {
        viewModelScope.launch {
            val unit = preferencesRepository.getPreferences().weightUnit
            val existing = weightRepository.getById(id)
            if (existing == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        generalError = "Registro não encontrado."
                    )
                }
            } else {
                val displayWeight = UnitConverter.toDisplayWeight(existing.weightKg, unit)
                val parsedNote = WeightContextTags.parse(existing.note)
                _uiState.update {
                    it.copy(
                        weightUnit = unit,
                        weightInput = UnitConverter.formatDecimal(displayWeight, 1),
                        dateInput = DateTimeUtils.formatDateBr(existing.recordedAtEpochMillis),
                        timeInput = DateTimeUtils.formatTimeBr(existing.recordedAtEpochMillis),
                        selectedTags = parsedNote.tags,
                        noteInput = parsedNote.freeText,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onWeightChange(value: String) {
        if (value.length <= 10) {
            _uiState.update { it.copy(weightInput = value, weightError = null, generalError = null) }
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

    fun onToggleTag(tag: String) {
        _uiState.update { state ->
            val updated = if (tag in state.selectedTags) {
                state.selectedTags - tag
            } else {
                state.selectedTags + tag
            }
            state.copy(selectedTags = updated, generalError = null)
        }
    }

    fun onNoteChange(value: String) {
        if (value.length <= MAX_NOTE_LENGTH) {
            _uiState.update { it.copy(noteInput = value, generalError = null) }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return

        val weightResult = InputValidator.validateWeight(
            raw = state.weightInput,
            unit = state.weightUnit,
            fieldLabel = "peso"
        )
        val dateTimeResult = DateTimeUtils.parseDateTimeBr(
            dateBr = state.dateInput,
            timeBr = state.timeInput
        )

        val weightError = (weightResult as? ValidationResult.Invalid)?.errorMessage
        val dateTimeError = (dateTimeResult as? ValidationResult.Invalid)?.errorMessage

        if (weightError != null || dateTimeError != null) {
            _uiState.update {
                it.copy(
                    weightError = weightError,
                    dateTimeError = dateTimeError
                )
            }
            return
        }

        val entry = WeightEntry(
            id = state.entryId ?: 0L,
            weightKg = (weightResult as ValidationResult.Valid).value,
            recordedAtEpochMillis = (dateTimeResult as ValidationResult.Valid).value,
            note = WeightContextTags.compose(
                tags = state.selectedTags,
                freeText = state.noteInput,
                maxLength = MAX_NOTE_LENGTH
            )
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, generalError = null) }
            try {
                val savedEntry = if (state.isEditing) {
                    weightRepository.update(entry)
                    entry
                } else {
                    val insertedId = weightRepository.insert(entry)
                    entry.copy(id = insertedId)
                }
                preferencesRepository.markWeightLoggedDateIso(
                    DateTimeUtils.formatDateIso(savedEntry.recordedAtEpochMillis)
                )
                cloudSyncRepository.pushWeight(savedEntry)
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        generalError = "Não foi possível salvar o registro agora. Tente novamente."
                    )
                }
            }
        }
    }

    companion object {
        const val MAX_NOTE_LENGTH = 200
    }
}

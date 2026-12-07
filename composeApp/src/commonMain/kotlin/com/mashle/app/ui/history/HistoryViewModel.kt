package com.mashle.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.repository.CloudSyncRepository
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.domain.util.ConsistencyCalendarCalculator
import com.mashle.app.domain.util.MonthlyHeatmapData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryFilter(val labelPtBr: String) {
    ALL("Todos"),
    WEIGHTS("Peso"),
    MEASUREMENTS("Medidas")
}

sealed interface HistoryItem {
    val recordedAtEpochMillis: Long
    val uniqueKey: String

    data class Weight(val entry: WeightEntry) : HistoryItem {
        override val recordedAtEpochMillis: Long get() = entry.recordedAtEpochMillis
        override val uniqueKey: String get() = "w_${entry.id}"
    }

    data class Measurement(val entry: MeasurementEntry) : HistoryItem {
        override val recordedAtEpochMillis: Long get() = entry.recordedAtEpochMillis
        override val uniqueKey: String get() = "m_${entry.id}"
    }
}

data class HistoryUiState(
    val selectedFilter: HistoryFilter = HistoryFilter.ALL,
    val items: List<HistoryItem> = emptyList(),
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val heatmap: MonthlyHeatmapData? = null,
    val pendingDeleteItem: HistoryItem? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel da tela de Histórico.
 * Unifica os registros de peso e medidas em ordem cronológica decrescente,
 * com filtro por tipo e exclusão protegida por confirmação.
 */
class HistoryViewModel(
    private val weightRepository: WeightRepository,
    private val measurementRepository: MeasurementRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(HistoryFilter.ALL)
    private val monthOffset = MutableStateFlow(0)
    private val pendingDelete = MutableStateFlow<HistoryItem?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val combinedData = combine(
        weightRepository.observeAll(),
        measurementRepository.observeAll(),
        preferencesRepository.observePreferences(),
        selectedFilter,
        monthOffset
    ) { weights, measurements, prefs, filter, offset ->
        val weightItems = if (filter == HistoryFilter.ALL || filter == HistoryFilter.WEIGHTS) {
            weights.map { HistoryItem.Weight(it) }
        } else {
            emptyList()
        }

        val measurementItems = if (filter == HistoryFilter.ALL || filter == HistoryFilter.MEASUREMENTS) {
            measurements.map { HistoryItem.Measurement(it) }
        } else {
            emptyList()
        }

        val merged = (weightItems + measurementItems)
            .sortedByDescending { it.recordedAtEpochMillis }

        val heatmap = ConsistencyCalendarCalculator.buildMonthlyHeatmap(
            weights = weights,
            measurements = measurements,
            workoutDatesIso = prefs.workoutDatesIso,
            hydrationGoalDatesIso = prefs.hydrationGoalDatesIso,
            monthOffset = offset
        )

        CombinedHistoryPayload(
            items = merged,
            weightUnit = prefs.weightUnit,
            lengthUnit = prefs.lengthUnit,
            filter = filter,
            heatmap = heatmap
        )
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        combinedData,
        pendingDelete,
        errorMessage
    ) { payload, deleteCandidate, error ->
        HistoryUiState(
            selectedFilter = payload.filter,
            items = payload.items,
            weightUnit = payload.weightUnit,
            lengthUnit = payload.lengthUnit,
            heatmap = payload.heatmap,
            pendingDeleteItem = deleteCandidate,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun onFilterSelected(filter: HistoryFilter) {
        selectedFilter.value = filter
    }

    fun onPreviousMonth() {
        monthOffset.value = (monthOffset.value - 1).coerceAtLeast(-24)
    }

    fun onNextMonth() {
        monthOffset.value = (monthOffset.value + 1).coerceAtMost(0)
    }

    fun onRequestDelete(item: HistoryItem) {
        pendingDelete.value = item
        errorMessage.value = null
    }

    fun onCancelDelete() {
        pendingDelete.value = null
    }

    fun onConfirmDelete() {
        val target = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch {
            try {
                when (target) {
                    is HistoryItem.Weight -> {
                        weightRepository.deleteById(target.entry.id)
                        cloudSyncRepository.deleteWeight(target.entry.id)
                    }
                    is HistoryItem.Measurement -> {
                        measurementRepository.deleteById(target.entry.id)
                        cloudSyncRepository.deleteMeasurement(target.entry.id)
                    }
                }
            } catch (_: Exception) {
                errorMessage.value = "Não foi possível excluir o registro agora. Tente novamente."
            }
        }
    }
}

private data class CombinedHistoryPayload(
    val items: List<HistoryItem>,
    val weightUnit: WeightUnit,
    val lengthUnit: LengthUnit,
    val filter: HistoryFilter,
    val heatmap: MonthlyHeatmapData
)

package com.mashle.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.domain.util.BmiResult
import com.mashle.app.domain.util.BodyMeasurementType
import com.mashle.app.domain.util.ChartDataPoint
import com.mashle.app.domain.util.ChartPeriod
import com.mashle.app.domain.util.GoalProgressResult
import com.mashle.app.domain.util.HealthMetricsCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

private data class HomeChartFilterState(
    val period: ChartPeriod = ChartPeriod.DAYS_30,
    val showMovingAverage: Boolean = true,
    val selectedMeasurementType: BodyMeasurementType? = null
)

data class HomeUiState(
    val userName: String = "",
    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,
    val latestWeight: WeightEntry? = null,
    val deltaFromPreviousKg: Double? = null,
    val targetWeightKg: Double? = null,
    val bmiResult: BmiResult? = null,
    val goalProgress: GoalProgressResult? = null,
    val selectedPeriod: ChartPeriod = ChartPeriod.DAYS_30,
    val showMovingAverage: Boolean = true,
    val weightChartPoints: List<ChartDataPoint> = emptyList(),
    val latestTrendKg: Double? = null,
    val latestMeasurement: MeasurementEntry? = null,
    val selectedMeasurementType: BodyMeasurementType = BodyMeasurementType.WAIST,
    val availableMeasurementTypes: List<BodyMeasurementType> = emptyList(),
    val measurementChartPoints: List<ChartDataPoint> = emptyList(),
    val measurementPeriodDeltaCm: Double? = null
)

/**
 * ViewModel da tela inicial (Dashboard) do Mashle:
 * - Peso atual, IMC, progresso até a meta e tendência (média móvel de 7 dias).
 * - Gráfico interativo de peso + gráfico interativo de medidas corporais.
 */
class HomeViewModel(
    userProfileRepository: UserProfileRepository,
    weightRepository: WeightRepository,
    measurementRepository: MeasurementRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(HomeChartFilterState())

    val uiState: StateFlow<HomeUiState> = combine(
        userProfileRepository.observeProfile(),
        weightRepository.observeAll(),
        measurementRepository.observeAll(),
        preferencesRepository.observePreferences(),
        filterState
    ) { profile, weightsDesc, measurementsDesc, prefs, filters ->
        val latestWeight = weightsDesc.firstOrNull()
        val previousWeight = weightsDesc.getOrNull(1)
        val oldestWeight = weightsDesc.lastOrNull()

        val deltaKg = if (latestWeight != null && previousWeight != null) {
            latestWeight.weightKg - previousWeight.weightKg
        } else {
            null
        }

        val bmi = if (latestWeight != null && profile != null) {
            HealthMetricsCalculator.calculateBmi(
                weightKg = latestWeight.weightKg,
                heightCm = profile.heightCm
            )
        } else {
            null
        }

        val goalProgress = if (latestWeight != null && oldestWeight != null && profile != null) {
            HealthMetricsCalculator.calculateGoalProgress(
                startWeightKg = oldestWeight.weightKg,
                currentWeightKg = latestWeight.weightKg,
                targetWeightKg = profile.targetWeightKg
            )
        } else {
            null
        }

        val weightChartPoints = HealthMetricsCalculator.buildWeightChartPoints(
            allEntries = weightsDesc,
            period = filters.period
        )

        val availableMeasurementTypes = BodyMeasurementType.entries.filter { type ->
            measurementsDesc.any { type.extractCm(it) != null }
        }
        val activeMeasurementType = filters.selectedMeasurementType
            ?: availableMeasurementTypes.firstOrNull()
            ?: BodyMeasurementType.WAIST

        val measurementChartPoints = HealthMetricsCalculator.buildMeasurementChartPoints(
            allMeasurements = measurementsDesc,
            type = activeMeasurementType,
            period = filters.period
        )

        val measurementDeltaCm = if (measurementChartPoints.size >= 2) {
            measurementChartPoints.last().value - measurementChartPoints.first().value
        } else {
            null
        }

        HomeUiState(
            userName = profile?.name.orEmpty(),
            weightUnit = prefs.weightUnit,
            lengthUnit = prefs.lengthUnit,
            latestWeight = latestWeight,
            deltaFromPreviousKg = deltaKg,
            targetWeightKg = profile?.targetWeightKg,
            bmiResult = bmi,
            goalProgress = goalProgress,
            selectedPeriod = filters.period,
            showMovingAverage = filters.showMovingAverage,
            weightChartPoints = weightChartPoints,
            latestTrendKg = weightChartPoints.lastOrNull()?.trendValue,
            latestMeasurement = measurementsDesc.firstOrNull(),
            selectedMeasurementType = activeMeasurementType,
            availableMeasurementTypes = availableMeasurementTypes,
            measurementChartPoints = measurementChartPoints,
            measurementPeriodDeltaCm = measurementDeltaCm
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun onPeriodSelected(period: ChartPeriod) {
        filterState.value = filterState.value.copy(period = period)
    }

    fun onToggleMovingAverage() {
        filterState.value = filterState.value.copy(
            showMovingAverage = !filterState.value.showMovingAverage
        )
    }

    fun onMeasurementTypeSelected(type: BodyMeasurementType) {
        filterState.value = filterState.value.copy(selectedMeasurementType = type)
    }
}

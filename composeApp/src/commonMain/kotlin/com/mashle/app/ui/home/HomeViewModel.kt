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
import com.mashle.app.domain.util.ChartPeriod
import com.mashle.app.domain.util.GoalProgressResult
import com.mashle.app.domain.util.HealthMetricsCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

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
    val chartEntries: List<WeightEntry> = emptyList(),
    val latestMeasurement: MeasurementEntry? = null
)

/**
 * ViewModel da tela inicial (Dashboard) do Mashle.
 *
 * Combina reativamente perfil, pesos, medidas, preferências e filtro do gráfico:
 * sempre que você registrar/editar um peso ou mudar de unidade, a tela atualiza na hora.
 */
class HomeViewModel(
    userProfileRepository: UserProfileRepository,
    weightRepository: WeightRepository,
    measurementRepository: MeasurementRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(ChartPeriod.DAYS_30)

    val uiState: StateFlow<HomeUiState> = combine(
        userProfileRepository.observeProfile(),
        weightRepository.observeAll(),
        measurementRepository.observeAll(),
        preferencesRepository.observePreferences(),
        selectedPeriod
    ) { profile, weightsDesc, measurementsDesc, prefs, period ->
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

        val chartEntries = HealthMetricsCalculator.filterWeightsForChart(
            entries = weightsDesc,
            period = period
        )

        HomeUiState(
            userName = profile?.name.orEmpty(),
            weightUnit = prefs.weightUnit,
            lengthUnit = prefs.lengthUnit,
            latestWeight = latestWeight,
            deltaFromPreviousKg = deltaKg,
            targetWeightKg = profile?.targetWeightKg,
            bmiResult = bmi,
            goalProgress = goalProgress,
            selectedPeriod = period,
            chartEntries = chartEntries,
            latestMeasurement = measurementsDesc.firstOrNull()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun onPeriodSelected(period: ChartPeriod) {
        selectedPeriod.value = period
    }
}

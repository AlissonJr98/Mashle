package com.mashle.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mashle.app.domain.model.ActivityLevel
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.Sex
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.repository.MeasurementRepository
import com.mashle.app.domain.repository.PreferencesRepository
import com.mashle.app.domain.repository.UserProfileRepository
import com.mashle.app.domain.repository.WeightRepository
import com.mashle.app.domain.util.BeforeAfterComparison
import com.mashle.app.domain.util.BmiResult
import com.mashle.app.domain.util.BodyFatResult
import com.mashle.app.domain.util.BodyMeasurementType
import com.mashle.app.domain.util.ChartDataPoint
import com.mashle.app.domain.util.ChartPeriod
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.GoalProgressResult
import com.mashle.app.domain.util.GoalProjectionResult
import com.mashle.app.domain.util.HealthMetricsCalculator
import com.mashle.app.domain.util.MonthlySummary
import com.mashle.app.domain.util.NutritionEstimate
import com.mashle.app.domain.util.NutritionMetricsCalculator
import com.mashle.app.domain.util.SmartInsight
import com.mashle.app.domain.util.SmartInsightsCalculator
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.domain.util.WaistHeightResult
import com.mashle.app.domain.util.WeightContextTags
import com.mashle.app.domain.widget.WidgetSnapshot
import com.mashle.app.domain.widget.WidgetUpdater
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
    val discreteModeEnabled: Boolean = false,
    val latestWeight: WeightEntry? = null,
    val deltaFromPreviousKg: Double? = null,
    val targetWeightKg: Double? = null,
    val bmiResult: BmiResult? = null,
    val bodyFatResult: BodyFatResult? = null,
    val waistHeightResult: WaistHeightResult? = null,
    val bodyFatMissingHint: String? = null,
    val monthlySummary: MonthlySummary? = null,
    val goalProgress: GoalProgressResult? = null,
    val goalProjection: GoalProjectionResult? = null,
    val beforeAfterComparison: BeforeAfterComparison? = null,
    val selectedPeriod: ChartPeriod = ChartPeriod.DAYS_30,
    val showMovingAverage: Boolean = true,
    val weightChartPoints: List<ChartDataPoint> = emptyList(),
    val latestTrendKg: Double? = null,
    val latestMeasurement: MeasurementEntry? = null,
    val selectedMeasurementType: BodyMeasurementType = BodyMeasurementType.WAIST,
    val availableMeasurementTypes: List<BodyMeasurementType> = emptyList(),
    val measurementChartPoints: List<ChartDataPoint> = emptyList(),
    val measurementPeriodDeltaCm: Double? = null,
    val waterIntakeMl: Int = 0,
    val waterTargetMl: Int = 2450,
    val trainedToday: Boolean = false,
    val workoutsThisMonth: Int = 0,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val nutritionEstimate: NutritionEstimate? = null,
    val smartInsights: List<SmartInsight> = emptyList()
)

/**
 * ViewModel da tela inicial (Dashboard) do Mashle:
 * - Peso atual, IMC, composição corporal (US Navy + RCA), resumo mensal e meta.
 * - Gráfico interativo de peso (+ média 7 dias) e gráfico interativo de medidas.
 */
class HomeViewModel(
    userProfileRepository: UserProfileRepository,
    weightRepository: WeightRepository,
    measurementRepository: MeasurementRepository,
    private val preferencesRepository: PreferencesRepository,
    private val widgetUpdater: WidgetUpdater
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
        val latestMeasurement = measurementsDesc.firstOrNull()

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

        // Busca os valores mais recentes de cintura, pescoço e quadril (mesmo se lançados em dias diferentes)
        val latestWaist = measurementsDesc.firstNotNullOfOrNull { it.waistCm }
        val latestNeck = measurementsDesc.firstNotNullOfOrNull { it.neckCm }
        val latestHip = measurementsDesc.firstNotNullOfOrNull { it.hipCm }

        val bodyFat = if (profile != null) {
            HealthMetricsCalculator.calculateUsNavyBodyFat(
                sex = profile.sex,
                heightCm = profile.heightCm,
                waistCm = latestWaist,
                neckCm = latestNeck,
                hipCm = latestHip,
                latestWeightKg = latestWeight?.weightKg
            )
        } else {
            null
        }

        val waistHeight = if (profile != null) {
            HealthMetricsCalculator.calculateWaistToHeightRatio(
                waistCm = latestWaist,
                heightCm = profile.heightCm
            )
        } else {
            null
        }

        val bodyFatHint = if (profile != null && bodyFat == null) {
            val missing = buildList {
                if (latestWaist == null) add("Cintura")
                if (latestNeck == null) add("Pescoço")
                if (profile.sex == Sex.FEMALE && latestHip == null) add("Quadril")
            }
            if (missing.isNotEmpty()) {
                "Registre ${missing.joinToString(", ")} em Medidas para estimar seu % de gordura (US Navy)."
            } else {
                null
            }
        } else {
            null
        }

        val monthlySummary = if (weightsDesc.isNotEmpty() || measurementsDesc.isNotEmpty()) {
            HealthMetricsCalculator.calculateMonthlySummary(weightsDesc, measurementsDesc)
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

        val goalProjection = if (profile != null && weightsDesc.isNotEmpty()) {
            HealthMetricsCalculator.calculateGoalProjection(
                weights = weightsDesc,
                targetWeightKg = profile.targetWeightKg
            )
        } else {
            null
        }

        val beforeAfterComparison = HealthMetricsCalculator.calculateBeforeAfterComparison(
            profile = profile,
            weights = weightsDesc,
            measurements = measurementsDesc
        )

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

        // Atualiza o Widget da tela inicial respeitando o bloqueio biométrico e o Modo Discreto
        if (prefs.biometricLockEnabled || prefs.discreteModeEnabled) {
            widgetUpdater.update(
                WidgetSnapshot(
                    weightLabel = "",
                    goalLabel = "",
                    progressPercent = 0,
                    isPrivateLocked = true
                )
            )
        } else if (latestWeight != null) {
            val weightLabel = UnitConverter.formatWeight(latestWeight.weightKg, prefs.weightUnit)
            val pct = ((goalProgress?.progressFraction ?: 0f) * 100f).toInt().coerceIn(0, 100)
            val goalLabel = when {
                goalProgress == null -> "Acompanhe sua evolução"
                goalProgress.isGoalReached -> "Meta atingida!"
                else -> "Meta: ${UnitConverter.formatWeight(goalProgress.targetWeightKg, prefs.weightUnit)}"
            }
            widgetUpdater.update(
                WidgetSnapshot(
                    weightLabel = weightLabel,
                    goalLabel = goalLabel,
                    progressPercent = pct,
                    isPrivateLocked = false
                )
            )
        } else {
            widgetUpdater.clear()
        }

        val nowMillis = DateTimeUtils.nowEpochMillis()
        val todayDateBr = DateTimeUtils.formatDateBr(nowMillis)
        val todayIso = DateTimeUtils.formatDateIso(nowMillis)
        val currentMonthPrefix = todayIso.take(7)
        val currentWaterMl = if (prefs.waterIntakeDateBr == todayDateBr) prefs.waterIntakeMl else 0
        val targetWaterMl = WeightContextTags.recommendedDailyWaterMl(latestWeight?.weightKg)
        val trainedToday = todayIso in prefs.workoutDatesIso
        val workoutsThisMonth = prefs.workoutDatesIso.count { it.startsWith(currentMonthPrefix) }

        val nutritionEstimate = if (profile != null && latestWeight != null) {
            NutritionMetricsCalculator.calculateNutritionEstimate(
                profile = profile,
                currentWeightKg = latestWeight.weightKg,
                activityLevel = prefs.activityLevel
            )
        } else {
            null
        }

        val smartInsights = SmartInsightsCalculator.buildInsights(
            weightsDesc = weightsDesc,
            measurementsDesc = measurementsDesc,
            weightUnit = prefs.weightUnit,
            lengthUnit = prefs.lengthUnit
        )

        HomeUiState(
            userName = profile?.name.orEmpty(),
            weightUnit = prefs.weightUnit,
            lengthUnit = prefs.lengthUnit,
            discreteModeEnabled = prefs.discreteModeEnabled,
            latestWeight = latestWeight,
            deltaFromPreviousKg = deltaKg,
            targetWeightKg = profile?.targetWeightKg,
            bmiResult = bmi,
            bodyFatResult = bodyFat,
            waistHeightResult = waistHeight,
            bodyFatMissingHint = bodyFatHint,
            monthlySummary = monthlySummary,
            goalProgress = goalProgress,
            goalProjection = goalProjection,
            beforeAfterComparison = beforeAfterComparison,
            selectedPeriod = filters.period,
            showMovingAverage = filters.showMovingAverage,
            weightChartPoints = weightChartPoints,
            latestTrendKg = weightChartPoints.lastOrNull()?.trendValue,
            latestMeasurement = latestMeasurement,
            selectedMeasurementType = activeMeasurementType,
            availableMeasurementTypes = availableMeasurementTypes,
            measurementChartPoints = measurementChartPoints,
            measurementPeriodDeltaCm = measurementDeltaCm,
            waterIntakeMl = currentWaterMl,
            waterTargetMl = targetWaterMl,
            trainedToday = trainedToday,
            workoutsThisMonth = workoutsThisMonth,
            activityLevel = prefs.activityLevel,
            nutritionEstimate = nutritionEstimate,
            smartInsights = smartInsights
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

    fun onToggleDiscreteMode() {
        val current = preferencesRepository.getPreferences().discreteModeEnabled
        preferencesRepository.setDiscreteModeEnabled(!current)
    }

    fun onAddWater(deltaMl: Int) {
        val nowMillis = DateTimeUtils.nowEpochMillis()
        val todayBr = DateTimeUtils.formatDateBr(nowMillis)
        val todayIso = DateTimeUtils.formatDateIso(nowMillis)
        preferencesRepository.addWaterIntakeMl(deltaMl, todayBr)
        val updatedMl = preferencesRepository.getPreferences().waterIntakeMl
        val targetMl = uiState.value.waterTargetMl
        preferencesRepository.markHydrationGoalDate(todayIso, reached = updatedMl >= targetMl)
    }

    fun onToggleWorkoutToday() {
        val todayIso = DateTimeUtils.todayIso()
        preferencesRepository.toggleWorkoutDate(todayIso)
    }

    fun onActivityLevelSelected(level: ActivityLevel) {
        preferencesRepository.setActivityLevel(level)
    }
}

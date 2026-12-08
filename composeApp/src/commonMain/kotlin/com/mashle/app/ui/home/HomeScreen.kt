package com.mashle.app.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.model.ActivityLevel
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.util.BeforeAfterComparison
import com.mashle.app.domain.util.BodyFatResult
import com.mashle.app.domain.util.BodyMeasurementType
import com.mashle.app.domain.util.ChartPeriod
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.GoalPaceStatus
import com.mashle.app.domain.util.GoalProgressResult
import com.mashle.app.domain.util.GoalProjectionResult
import com.mashle.app.domain.util.MonthlySummary
import com.mashle.app.domain.util.NutritionEstimate
import com.mashle.app.domain.util.SmartInsight
import com.mashle.app.domain.util.SmartInsightTone
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.domain.util.WaistHeightResult
import com.mashle.app.ui.components.MashleAnimatedProgressBar
import com.mashle.app.ui.components.MashleCard
import com.mashle.app.ui.components.MashleFadeInItem
import com.mashle.app.ui.components.MashleHeroCard
import com.mashle.app.ui.components.MashleIconBadge
import com.mashle.app.ui.components.MashleLogoMark
import com.mashle.app.ui.components.MashlePrimaryButton
import com.mashle.app.ui.components.MashleSecondaryButton
import com.mashle.app.ui.theme.MashleAmber
import com.mashle.app.ui.theme.MashleMintGlow
import com.mashle.app.ui.theme.MashleNeonMint
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

/**
 * Tela inicial (Dashboard) do Mashle 3.0:
 * - Cartão Hero com a identidade da logo (#293237 + #7CE7AA), peso atual, IMC e variação.
 * - Botões modernos com gradiente e micro-animações elásticas.
 * - Barra animada de progresso até a meta.
 * - Gráfico Bézier interativo de peso com toque/arraste e linha de tendência (média móvel 7 dias).
 * - Gráfico Bézier interativo de evolução das medidas corporais + últimas medidas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onAddWeightClick: () -> Unit,
    onAddMeasurementClick: () -> Unit,
    onOpenProgressPhotosClick: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Cabeçalho com marca Mashle + botão de Modo Discreto (👁️)
        MashleFadeInItem(index = 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    MashleLogoMark(size = 44.dp, cornerRadius = 13.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (state.userName.isNotBlank()) "Olá, ${state.userName}!" else "Mashle",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (state.discreteModeEnabled) {
                                "Modo discreto ativo — valores ocultos"
                            } else {
                                "Acompanhe sua evolução corporal"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (state.discreteModeEnabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    IconButton(onClick = viewModel::onToggleDiscreteMode) {
                        Icon(
                            imageVector = if (state.discreteModeEnabled) {
                                Icons.Filled.VisibilityOff
                            } else {
                                Icons.Filled.Visibility
                            },
                            contentDescription = if (state.discreteModeEnabled) {
                                "Mostrar valores"
                            } else {
                                "Modo discreto (ocultar peso)"
                            },
                            tint = if (state.discreteModeEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        // Cartão Hero principal: Peso atual + IMC + Variação
        MashleFadeInItem(index = 1) {
            CurrentWeightAndBmiHeroCard(state = state)
        }

        // Atalhos rápidos com botões modernos animados
        MashleFadeInItem(index = 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MashlePrimaryButton(
                    text = "Registrar peso",
                    icon = Icons.Filled.Add,
                    onClick = onAddWeightClick,
                    modifier = Modifier.weight(1.15f)
                )

                MashleSecondaryButton(
                    text = "Medidas",
                    icon = Icons.Filled.Straighten,
                    onClick = onAddMeasurementClick,
                    modifier = Modifier.weight(0.85f)
                )
            }
        }

        // Mini-tracker de hidratação diária (Água)
        MashleFadeInItem(index = 2) {
            HydrationTrackerCard(
                intakeMl = state.waterIntakeMl,
                targetMl = state.waterTargetMl,
                onAddWater = viewModel::onAddWater
            )
        }

        // Mini check-in rápido de treino ("Treinei hoje 💪")
        MashleFadeInItem(index = 2) {
            WorkoutCheckInCard(
                trainedToday = state.trainedToday,
                workoutsThisMonth = state.workoutsThisMonth,
                onToggleWorkout = viewModel::onToggleWorkoutToday
            )
        }

        // Cartão de progresso animado até a meta
        state.goalProgress?.let { progress ->
            MashleFadeInItem(index = 3) {
                GoalProgressCard(
                    progress = progress,
                    weightUnit = state.weightUnit,
                    discreteMode = state.discreteModeEnabled
                )
            }
        }

        // Cartão de Ritmo Semanal & Previsão da Meta
        state.goalProjection?.let { projection ->
            MashleFadeInItem(index = 3) {
                GoalProjectionCard(
                    projection = projection,
                    weightUnit = state.weightUnit
                )
            }
        }

        // Insights inteligentes (platô, recomposição corporal, tags de horário e constância)
        if (state.smartInsights.isNotEmpty()) {
            MashleFadeInItem(index = 3) {
                SmartInsightsCard(insights = state.smartInsights)
            }
        }

        // Cartão do gráfico interativo de peso + tendência 7d
        MashleFadeInItem(index = 4) {
            MashleCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MashleIconBadge(icon = Icons.AutoMirrored.Filled.ShowChart)
                        Column {
                            Text(
                                text = "Evolução do peso",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = when {
                                    state.discreteModeEnabled -> "Tendência 7d: ••• ${state.weightUnit.symbol}"
                                    state.latestTrendKg != null -> "Tendência 7d: ${UnitConverter.formatWeight(state.latestTrendKg!!, state.weightUnit)}"
                                    else -> "Curva histórica no período"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FilterChip(
                        selected = state.showMovingAverage,
                        onClick = viewModel::onToggleMovingAverage,
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (state.showMovingAverage) MashleAmber else MaterialTheme.colorScheme.outline)
                            )
                        },
                        label = {
                            Text(
                                text = "Média 7d",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MashleAmber.copy(alpha = 0.18f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChartPeriod.entries.forEach { period ->
                        val selected = state.selectedPeriod == period
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.onPeriodSelected(period) },
                            label = {
                                Text(
                                    text = period.labelPtBr,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                WeightEvolutionChart(
                    pointsAscending = state.weightChartPoints,
                    weightUnit = state.weightUnit,
                    targetWeightKg = state.targetWeightKg,
                    showTrendLine = state.showMovingAverage,
                    hideExactValues = state.discreteModeEnabled
                )

                if (state.targetWeightKg != null && state.weightChartPoints.isNotEmpty()) {
                    val goalDisplay = if (state.discreteModeEnabled) {
                        "••• ${state.weightUnit.symbol}"
                    } else {
                        UnitConverter.formatWeight(state.targetWeightKg!!, state.weightUnit)
                    }
                    Text(
                        text = "Linha tracejada indica sua meta ($goalDisplay) quando está na faixa do gráfico.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Cartão "Dia 1 vs. Agora" (Comparativo desde o início)
        state.beforeAfterComparison?.let { comparison ->
            MashleFadeInItem(index = 5) {
                BeforeAfterCard(
                    comparison = comparison,
                    weightUnit = state.weightUnit,
                    lengthUnit = state.lengthUnit,
                    discreteMode = state.discreteModeEnabled
                )
            }
        }

        // Cartão de evolução das medidas corporais (interativo por parte do corpo)
        if (state.availableMeasurementTypes.isNotEmpty()) {
            MashleFadeInItem(index = 5) {
                MeasurementEvolutionCard(
                    state = state,
                    onSelectType = viewModel::onMeasurementTypeSelected
                )
            }
        }

        // Cartão de Composição Corporal (% Gordura US Navy + Relação Cintura-Altura)
        if (state.bodyFatResult != null || state.waistHeightResult != null || state.bodyFatMissingHint != null) {
            MashleFadeInItem(index = 6) {
                BodyCompositionCard(
                    bodyFat = state.bodyFatResult,
                    waistHeight = state.waistHeightResult,
                    missingHint = state.bodyFatMissingHint,
                    weightUnit = state.weightUnit,
                    onAddMeasurementClick = onAddMeasurementClick
                )
            }
        }

        // Cartão de Energia & Proteína (TMB, TDEE e meta educativa de calorias/proteína)
        state.nutritionEstimate?.let { estimate ->
            MashleFadeInItem(index = 6) {
                NutritionEstimateCard(
                    estimate = estimate,
                    selectedLevel = state.activityLevel,
                    onSelectLevel = viewModel::onActivityLevelSelected
                )
            }
        }

        // Cartão "Seu mês no Mashle" (Resumo automático dos últimos 30 dias)
        state.monthlySummary?.takeIf { it.activeDaysCount > 0 }?.let { summary ->
            MashleFadeInItem(index = 7) {
                MonthlySummaryCard(
                    summary = summary,
                    weightUnit = state.weightUnit,
                    lengthUnit = state.lengthUnit,
                    discreteMode = state.discreteModeEnabled
                )
            }
        }

        // Cartão das últimas medidas corporais
        MashleFadeInItem(index = 8) {
            LatestMeasurementCard(
                entry = state.latestMeasurement,
                lengthUnit = state.lengthUnit
            )
        }

        // Cartão de acesso às Fotos de Progresso 100% locais e privadas
        MashleFadeInItem(index = 9) {
            MashleCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MashleIconBadge(icon = Icons.Filled.PhotoLibrary)
                    Column {
                        Text(
                            text = "Fotos de progresso privadas",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "100% locais no aparelho • Comparador Antes × Depois",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                MashleSecondaryButton(
                    text = "Abrir galeria privada",
                    icon = Icons.Filled.PhotoLibrary,
                    onClick = onOpenProgressPhotosClick,
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun BodyCompositionCard(
    bodyFat: BodyFatResult?,
    waistHeight: WaistHeightResult?,
    missingHint: String?,
    weightUnit: WeightUnit,
    onAddMeasurementClick: () -> Unit
) {
    MashleCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MashleIconBadge(icon = Icons.Filled.HealthAndSafety)
            Column {
                Text(
                    text = "Composição corporal",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Estimativa US Navy & relação cintura-altura",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (bodyFat != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "% Gordura (est.)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${UnitConverter.formatDecimal(bodyFat.percentage, 1)}%",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = bodyFat.category.labelPtBr,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (bodyFat.leanMassKg != null && bodyFat.fatMassKg != null) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Massa magra est.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = UnitConverter.formatWeight(bodyFat.leanMassKg, weightUnit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(
                                    text = "Massa gorda est.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = UnitConverter.formatWeight(bodyFat.fatMassKg, weightUnit),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        waistHeight?.let { rca ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Relação Cintura-Altura (RCA)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Referência saudável: 0,40 a 0,49",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = UnitConverter.formatDecimal(rca.ratio, 2),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = rca.category.labelPtBr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (missingHint != null) {
            Text(
                text = missingHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MashleSecondaryButton(
                text = "Completar medidas",
                icon = Icons.Filled.Straighten,
                onClick = onAddMeasurementClick,
                height = 44.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MonthlySummaryCard(
    summary: MonthlySummary,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    discreteMode: Boolean
) {
    MashleCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MashleIconBadge(
                    icon = Icons.Filled.CalendarMonth,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Column {
                    Text(
                        text = "Seu mês no Mashle",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Resumo automático dos últimos 30 dias",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${summary.activeDaysCount} dia(s)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (summary.averageWeightKg != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatTile(
                    label = "Média 30d",
                    value = if (discreteMode) "••• ${weightUnit.symbol}" else UnitConverter.formatWeight(summary.averageWeightKg, weightUnit),
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    label = "Menor peso",
                    value = if (discreteMode) "••• ${weightUnit.symbol}" else (summary.minWeightKg?.let { UnitConverter.formatWeight(it, weightUnit) } ?: "-"),
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    label = "Maior peso",
                    value = if (discreteMode) "••• ${weightUnit.symbol}" else (summary.maxWeightKg?.let { UnitConverter.formatWeight(it, weightUnit) } ?: "-"),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val footerBits = buildList {
            summary.weightChangeKg?.let { delta ->
                val sign = if (delta > 0.01) "+" else if (delta < -0.01) "-" else ""
                val fmt = UnitConverter.formatWeight(abs(delta), weightUnit)
                add("Peso 30d: $sign$fmt")
            }
            if (summary.averageWeightKg != null && summary.previous30dAverageKg != null) {
                val diff = summary.averageWeightKg - summary.previous30dAverageKg
                val sign = if (diff > 0.01) "+" else if (diff < -0.01) "-" else ""
                val fmt = UnitConverter.formatWeight(abs(diff), weightUnit)
                add("vs. mês anterior: $sign$fmt")
            }
            summary.waistChangeCm?.let { wDelta ->
                val sign = if (wDelta > 0.05) "+" else if (wDelta < -0.05) "-" else ""
                val fmt = UnitConverter.formatLength(abs(wDelta), lengthUnit)
                add("Cintura 30d: $sign$fmt")
            }
        }

        if (footerBits.isNotEmpty()) {
            Text(
                text = footerBits.joinToString("  •  "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeasurementEvolutionCard(
    state: HomeUiState,
    onSelectType: (BodyMeasurementType) -> Unit
) {
    MashleCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MashleIconBadge(
                    icon = Icons.Filled.Straighten,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Column {
                    Text(
                        text = "Evolução de medidas",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${state.selectedMeasurementType.labelPtBr} • ${state.selectedPeriod.labelPtBr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            state.measurementPeriodDeltaCm?.let { deltaCm ->
                val displayDelta = UnitConverter.toDisplayLength(abs(deltaCm), state.lengthUnit)
                val sign = when {
                    deltaCm > 0.05 -> "+"
                    deltaCm < -0.05 -> "-"
                    else -> ""
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = if (sign.isEmpty()) "0,0 ${state.lengthUnit.symbol}" else "$sign${UnitConverter.formatDecimal(displayDelta, 1)} ${state.lengthUnit.symbol}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.availableMeasurementTypes.forEach { type ->
                val selected = state.selectedMeasurementType == type
                FilterChip(
                    selected = selected,
                    onClick = { onSelectType(type) },
                    label = {
                        Text(
                            text = type.labelPtBr,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                )
            }
        }

        MeasurementEvolutionChart(
            pointsAscending = state.measurementChartPoints,
            lengthUnit = state.lengthUnit,
            measurementLabel = state.selectedMeasurementType.labelPtBr.lowercase()
        )
    }
}

@Composable
private fun CurrentWeightAndBmiHeroCard(state: HomeUiState) {
    MashleHeroCard {
        val latest = state.latestWeight
        if (latest == null) {
            Text(
                text = "PESO ATUAL",
                style = MaterialTheme.typography.labelMedium,
                color = MashleNeonMint
            )
            Text(
                text = "Comece sua jornada",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            Text(
                text = "Toque em \"Registrar peso\" abaixo para desbloquear seu IMC, barra de meta e gráfico animado!",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFC5D2D6)
            )
            return@MashleHeroCard
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PESO ATUAL",
                    style = MaterialTheme.typography.labelMedium,
                    color = MashleNeonMint
                )
                Text(
                    text = if (state.discreteModeEnabled) {
                        "••• ${state.weightUnit.symbol}"
                    } else {
                        UnitConverter.formatWeight(latest.weightKg, state.weightUnit)
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Text(
                    text = DateTimeUtils.formatDateTimeBr(latest.recordedAtEpochMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB5C4C9)
                )
            }

            state.bmiResult?.let { bmi ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, MashleNeonMint.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "IMC ${UnitConverter.formatDecimal(bmi.value, 1)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MashleMintGlow
                        )
                        Text(
                            text = bmi.category.labelPtBr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD5E3E7)
                        )
                    }
                }
            }
        }

        state.deltaFromPreviousKg?.let { deltaKg ->
            val displayDelta = UnitConverter.toDisplayWeight(abs(deltaKg), state.weightUnit)
            val sign = when {
                deltaKg > 0.01 -> "+"
                deltaKg < -0.01 -> "-"
                else -> ""
            }
            val trendIcon = when {
                deltaKg > 0.01 -> Icons.AutoMirrored.Filled.TrendingUp
                deltaKg < -0.01 -> Icons.AutoMirrored.Filled.TrendingDown
                else -> Icons.AutoMirrored.Filled.TrendingFlat
            }
            val text = if (sign.isEmpty()) {
                "Sem alteração desde o último registro"
            } else {
                "$sign${UnitConverter.formatDecimal(displayDelta, 1)} ${state.weightUnit.symbol} em relação ao registro anterior"
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = trendIcon,
                    contentDescription = null,
                    tint = MashleNeonMint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD5E3E7)
                )
            }
        }
    }
}

@Composable
private fun GoalProgressCard(
    progress: GoalProgressResult,
    weightUnit: WeightUnit,
    discreteMode: Boolean
) {
    val targetPercent = (progress.progressFraction * 100f).toInt().coerceIn(0, 100)
    val animatedPercent by animateIntAsState(
        targetValue = targetPercent,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "goal_percent"
    )
    val targetStr = if (discreteMode) "••• ${weightUnit.symbol}" else UnitConverter.formatWeight(progress.targetWeightKg, weightUnit)
    val remainingStr = if (discreteMode) "••• ${weightUnit.symbol}" else UnitConverter.formatWeight(progress.remainingKg, weightUnit)

    MashleCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MashleIconBadge(icon = Icons.Filled.Flag)
                Column {
                    Text(
                        text = "Progresso até a meta",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Alvo: $targetStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "$animatedPercent%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        MashleAnimatedProgressBar(progress = progress.progressFraction)

        val statusText = when {
            progress.isGoalReached -> "Meta atingida! Parabéns pela constância!"
            progress.isLosingGoal -> "Faltam $remainingStr para atingir sua meta"
            else -> "Faltam $remainingStr para alcançar seu objetivo"
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (progress.isGoalReached) FontWeight.SemiBold else FontWeight.Normal,
            color = if (progress.isGoalReached) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

@Composable
private fun HydrationTrackerCard(
    intakeMl: Int,
    targetMl: Int,
    onAddWater: (Int) -> Unit
) {
    val safeTarget = targetMl.coerceAtLeast(1500)
    val fraction = (intakeMl.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val percent = (fraction * 100f).toInt().coerceIn(0, 100)
    val goalReached = intakeMl >= safeTarget

    MashleCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MashleIconBadge(
                    icon = Icons.Filled.WaterDrop,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Column {
                    Text(
                        text = "Hidratação de hoje",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "$intakeMl ml de $safeTarget ml",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (goalReached) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer
                }
            ) {
                Text(
                    text = if (goalReached) "Meta ✓" else "$percent%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (goalReached) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        MashleAnimatedProgressBar(progress = fraction, height = 10.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MashleSecondaryButton(
                text = "+250 ml",
                onClick = { onAddWater(250) },
                height = 42.dp,
                modifier = Modifier.weight(1f)
            )
            MashleSecondaryButton(
                text = "+500 ml",
                onClick = { onAddWater(500) },
                height = 42.dp,
                modifier = Modifier.weight(1f)
            )
            if (intakeMl > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = { onAddWater(-250) },
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Desfazer 250 ml",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalProjectionCard(
    projection: GoalProjectionResult,
    weightUnit: WeightUnit
) {
    val badgeBg = when (projection.paceStatus) {
        GoalPaceStatus.REACHED, GoalPaceStatus.ON_TRACK -> MaterialTheme.colorScheme.primaryContainer
        GoalPaceStatus.TOO_FAST, GoalPaceStatus.PLATEAU -> MashleAmber.copy(alpha = 0.20f)
        GoalPaceStatus.AWAY_FROM_GOAL -> MaterialTheme.colorScheme.errorContainer
        GoalPaceStatus.INSUFFICIENT_DATA -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val badgeFg = when (projection.paceStatus) {
        GoalPaceStatus.REACHED, GoalPaceStatus.ON_TRACK -> MaterialTheme.colorScheme.onPrimaryContainer
        GoalPaceStatus.TOO_FAST, GoalPaceStatus.PLATEAU -> MaterialTheme.colorScheme.onSurface
        GoalPaceStatus.AWAY_FROM_GOAL -> MaterialTheme.colorScheme.onErrorContainer
        GoalPaceStatus.INSUFFICIENT_DATA -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    MashleCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                MashleIconBadge(icon = Icons.Filled.Speed)
                Column {
                    Text(
                        text = "Ritmo e previsão da meta",
                        style = MaterialTheme.typography.titleMedium
                    )
                    val paceLine = projection.weeklyRateKg?.let { rateKg ->
                        val sign = if (rateKg > 0.01) "+" else if (rateKg < -0.01) "-" else ""
                        val formatted = UnitConverter.formatWeight(abs(rateKg), weightUnit)
                        "Média: $sign$formatted / semana"
                    } ?: "Registre em dias diferentes para calcular"
                    Text(
                        text = paceLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = badgeBg
            ) {
                Text(
                    text = projection.paceStatus.labelPtBr,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        val insightText = when (projection.paceStatus) {
            GoalPaceStatus.REACHED ->
                "Você chegou na sua meta! Continue registrando para manter seu resultado."
            GoalPaceStatus.ON_TRACK -> {
                val dateLabel = projection.estimatedTargetEpochMillis?.let { DateTimeUtils.formatDateBr(it) }
                val days = projection.estimatedDaysToGoal
                if (dateLabel != null && days != null) {
                    "No ritmo atual, previsão estimada para $dateLabel (cerca de $days dias)."
                } else {
                    "Você está indo na direção certa com um ritmo constante."
                }
            }
            GoalPaceStatus.TOO_FAST -> {
                val dateLabel = projection.estimatedTargetEpochMillis?.let { DateTimeUtils.formatDateBr(it) }
                val extra = dateLabel?.let { " Previsão estimada: $it." }.orEmpty()
                "Seu ritmo está bem acelerado.$extra Prefira mudanças sustentáveis para preservar massa magra e saúde."
            }
            GoalPaceStatus.PLATEAU ->
                "Seu peso ficou estável nas últimas semanas. Oscilações pequenas e platôs fazem parte da jornada!"
            GoalPaceStatus.AWAY_FROM_GOAL ->
                "A tendência recente está se afastando da meta — vale revisar rotina, sono e hidratação."
            GoalPaceStatus.INSUFFICIENT_DATA ->
                "Com pelo menos 2 registros separados por alguns dias, o Mashle calcula seu ritmo semanal e a previsão de data."
        }

        Text(
            text = insightText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BeforeAfterCard(
    comparison: BeforeAfterComparison,
    weightUnit: WeightUnit,
    lengthUnit: LengthUnit,
    discreteMode: Boolean
) {
    MashleCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MashleIconBadge(icon = Icons.AutoMirrored.Filled.CompareArrows)
                Column {
                    Text(
                        text = "Dia 1 vs. Agora",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${DateTimeUtils.formatShortDateBr(comparison.startEpochMillis)} → ${DateTimeUtils.formatShortDateBr(comparison.currentEpochMillis)} (${comparison.daysElapsed} dia(s))",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (comparison.startWeightKg != null && comparison.currentWeightKg != null && comparison.weightDeltaKg != null) {
            val deltaSign = if (comparison.weightDeltaKg > 0.01) "+" else if (comparison.weightDeltaKg < -0.01) "-" else ""
            val deltaFormatted = UnitConverter.formatWeight(abs(comparison.weightDeltaKg), weightUnit)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatTile(
                    label = "Dia 1",
                    value = if (discreteMode) "••• ${weightUnit.symbol}" else UnitConverter.formatWeight(comparison.startWeightKg, weightUnit),
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    label = "Agora",
                    value = if (discreteMode) "••• ${weightUnit.symbol}" else UnitConverter.formatWeight(comparison.currentWeightKg, weightUnit),
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    label = "Total",
                    value = if (deltaSign.isEmpty()) "0,0 ${weightUnit.symbol}" else "$deltaSign$deltaFormatted",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (comparison.startBmi != null && comparison.currentBmi != null) {
            Text(
                text = "IMC: ${UnitConverter.formatDecimal(comparison.startBmi, 1)} → ${UnitConverter.formatDecimal(comparison.currentBmi, 1)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (comparison.measurementDeltas.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                comparison.measurementDeltas.forEach { item ->
                    val sign = if (item.deltaCm > 0.05) "+" else if (item.deltaCm < -0.05) "-" else ""
                    val fmt = UnitConverter.formatLength(abs(item.deltaCm), lengthUnit)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "${item.type.labelPtBr}: ${if (sign.isEmpty()) "0,0 ${lengthUnit.symbol}" else "$sign$fmt"}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LatestMeasurementCard(
    entry: MeasurementEntry?,
    lengthUnit: LengthUnit
) {
    MashleCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MashleIconBadge(
                icon = Icons.Filled.Straighten,
                tint = MaterialTheme.colorScheme.tertiary
            )
            Column {
                Text(
                    text = "Últimas medidas corporais",
                    style = MaterialTheme.typography.titleMedium
                )
                if (entry != null) {
                    Text(
                        text = DateTimeUtils.formatDateTimeBr(entry.recordedAtEpochMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (entry == null) {
            Text(
                text = "Você ainda não registrou medidas de cintura, quadril, peito, braço, coxa ou pescoço.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@MashleCard
        }

        val items = buildList {
            entry.waistCm?.let { add("Cintura" to UnitConverter.formatLength(it, lengthUnit)) }
            entry.hipCm?.let { add("Quadril" to UnitConverter.formatLength(it, lengthUnit)) }
            entry.chestCm?.let { add("Peito" to UnitConverter.formatLength(it, lengthUnit)) }
            entry.armCm?.let { add("Braço" to UnitConverter.formatLength(it, lengthUnit)) }
            entry.thighCm?.let { add("Coxa" to UnitConverter.formatLength(it, lengthUnit)) }
            entry.neckCm?.let { add("Pescoço" to UnitConverter.formatLength(it, lengthUnit)) }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { (label, value) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartInsightsCard(
    insights: List<SmartInsight>
) {
    MashleCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MashleIconBadge(
                icon = Icons.Filled.AutoAwesome,
                tint = MaterialTheme.colorScheme.primary
            )
            Column {
                Text(
                    text = "Insights do Mashle",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Análise automática dos seus registros e medidas",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            insights.forEach { insight ->
                val (bgColor, iconTint, iconVector) = when (insight.tone) {
                    SmartInsightTone.POSITIVE -> Triple(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.primary,
                        Icons.Filled.CheckCircle
                    )
                    SmartInsightTone.ATTENTION -> Triple(
                        MashleAmber.copy(alpha = 0.16f),
                        MashleAmber,
                        Icons.Filled.WarningAmber
                    )
                    SmartInsightTone.INFO -> Triple(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.tertiary,
                        Icons.Filled.Info
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = insight.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = insight.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NutritionEstimateCard(
    estimate: NutritionEstimate,
    selectedLevel: ActivityLevel,
    onSelectLevel: (ActivityLevel) -> Unit
) {
    MashleCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                MashleIconBadge(
                    icon = Icons.Filled.LocalFireDepartment,
                    tint = MashleAmber
                )
                Column {
                    Text(
                        text = "Energia e proteína",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Mifflin-St Jeor • ${estimate.activityLevel.descriptionPtBr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = estimate.goalMode.labelPtBr,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Seletor rápido de nível de atividade física
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ActivityLevel.entries.forEach { level ->
                val selected = level == selectedLevel
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLevel(level) },
                    label = {
                        Text(
                            text = level.shortLabelPtBr,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatTile(
                label = "TMB (repouso)",
                value = "${estimate.bmrKcal} kcal",
                modifier = Modifier.weight(1f)
            )
            SummaryStatTile(
                label = "Gasto (TDEE)",
                value = "${estimate.tdeeKcal} kcal",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Calorias p/ meta",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${estimate.suggestedCaloriesKcal} kcal/dia",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Proteína diária",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${estimate.proteinGramsPerDay} g/dia",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        Text(
            text = "Estimativa educativa baseada no seu perfil (${estimate.ageYears} anos) — não substitui avaliação nutricional.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WorkoutCheckInCard(
    trainedToday: Boolean,
    workoutsThisMonth: Int,
    onToggleWorkout: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    MashleCard(
        containerColor = if (trainedToday) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        borderColor = if (trainedToday) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MashleIconBadge(
                    icon = Icons.Filled.FitnessCenter,
                    tint = if (trainedToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column {
                    Text(
                        text = if (trainedToday) "Treino concluído hoje!" else "Treino de hoje",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "$workoutsThisMonth treino(s) registrado(s) neste mês",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (trainedToday) {
                MashleSecondaryButton(
                    text = "Feito ✓",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleWorkout()
                    },
                    height = 42.dp
                )
            } else {
                MashlePrimaryButton(
                    text = "Treinei 💪",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleWorkout()
                    },
                    height = 42.dp
                )
            }
        }
    }
}

package com.mashle.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.util.ChartPeriod
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.GoalProgressResult
import com.mashle.app.domain.util.UnitConverter
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

/**
 * Tela inicial (Dashboard) do Mashle:
 * - Peso atual, variação e classificação de IMC.
 * - Progresso visual até a meta de peso.
 * - Gráfico de evolução desenhado com Canvas (filtros: 7 dias, 30 dias, 3 meses, tudo).
 * - Resumo das últimas medidas corporais e atalhos rápidos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onAddWeightClick: () -> Unit,
    onAddMeasurementClick: () -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Cabeçalho de saudação
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (state.userName.isNotBlank()) "Olá, ${state.userName}!" else "Mashle",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Seu acompanhamento corporal local e privado",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Atalhos rápidos para registrar peso ou medidas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onAddWeightClick,
                modifier = Modifier.weight(1f)
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("Registrar peso")
            }

            OutlinedButton(
                onClick = onAddMeasurementClick,
                modifier = Modifier.weight(1f)
            ) {
                Icon(imageVector = Icons.Filled.Straighten, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("Medidas")
            }
        }

        // Cartão principal: Peso atual + IMC
        CurrentWeightAndBmiCard(state = state)

        // Cartão de progresso até a meta
        state.goalProgress?.let { progress ->
            GoalProgressCard(
                progress = progress,
                weightUnit = state.weightUnit
            )
        }

        // Cartão do gráfico de evolução em Canvas
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Evolução do peso",
                    style = MaterialTheme.typography.titleMedium
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ChartPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = state.selectedPeriod == period,
                            onClick = { viewModel.onPeriodSelected(period) },
                            label = { Text(period.labelPtBr) }
                        )
                    }
                }

                WeightEvolutionChart(
                    entriesAscending = state.chartEntries,
                    weightUnit = state.weightUnit,
                    targetWeightKg = state.targetWeightKg
                )

                if (state.targetWeightKg != null && state.chartEntries.isNotEmpty()) {
                    Text(
                        text = "Linha tracejada indica sua meta (${UnitConverter.formatWeight(state.targetWeightKg!!, state.weightUnit)}) quando está na faixa do gráfico.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Cartão das últimas medidas corporais
        LatestMeasurementCard(
            entry = state.latestMeasurement,
            lengthUnit = state.lengthUnit
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun CurrentWeightAndBmiCard(state: HomeUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val latest = state.latestWeight
            if (latest == null) {
                Text(
                    text = "Peso atual",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Nenhum peso registrado ainda. Toque em \"Registrar peso\" acima para ver seu IMC, progresso e gráfico!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Peso atual",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = UnitConverter.formatWeight(latest.weightKg, state.weightUnit),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = DateTimeUtils.formatDateTimeBr(latest.recordedAtEpochMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                // Selo de IMC
                state.bmiResult?.let { bmi ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "IMC ${UnitConverter.formatDecimal(bmi.value, 1)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = bmi.category.labelPtBr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Variação em relação ao registro anterior
            state.deltaFromPreviousKg?.let { deltaKg ->
                val displayDelta = UnitConverter.toDisplayWeight(abs(deltaKg), state.weightUnit)
                val sign = when {
                    deltaKg > 0.01 -> "+"
                    deltaKg < -0.01 -> "-"
                    else -> ""
                }
                val text = if (sign.isEmpty()) {
                    "Sem alteração desde o registro anterior"
                } else {
                    "$sign${UnitConverter.formatDecimal(displayDelta, 1)} ${state.weightUnit.symbol} em relação ao registro anterior"
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun GoalProgressCard(
    progress: GoalProgressResult,
    weightUnit: WeightUnit
) {
    val percent = (progress.progressFraction * 100f).toInt().coerceIn(0, 100)
    val targetStr = UnitConverter.formatWeight(progress.targetWeightKg, weightUnit)
    val remainingStr = UnitConverter.formatWeight(progress.remainingKg, weightUnit)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Progresso até a meta",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { progress.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val statusText = when {
                    progress.isGoalReached -> "Meta atingida! Parabéns!"
                    progress.isLosingGoal -> "Faltam $remainingStr para atingir"
                    else -> "Faltam $remainingStr para ganhar"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Meta: $targetStr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Últimas medidas corporais",
                style = MaterialTheme.typography.titleMedium
            )

            if (entry == null) {
                Text(
                    text = "Você ainda não registrou medidas de cintura, quadril, peito, braço, coxa ou pescoço.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            Text(
                text = DateTimeUtils.formatDateTimeBr(entry.recordedAtEpochMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val chips = buildList {
                entry.waistCm?.let { add("Cintura: ${UnitConverter.formatLength(it, lengthUnit)}") }
                entry.hipCm?.let { add("Quadril: ${UnitConverter.formatLength(it, lengthUnit)}") }
                entry.chestCm?.let { add("Peito: ${UnitConverter.formatLength(it, lengthUnit)}") }
                entry.armCm?.let { add("Braço: ${UnitConverter.formatLength(it, lengthUnit)}") }
                entry.thighCm?.let { add("Coxa: ${UnitConverter.formatLength(it, lengthUnit)}") }
                entry.neckCm?.let { add("Pescoço: ${UnitConverter.formatLength(it, lengthUnit)}") }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chips.forEach { label ->
                    AssistChip(
                        onClick = {},
                        label = { Text(label) }
                    )
                }
            }
        }
    }
}

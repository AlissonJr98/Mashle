package com.mashle.app.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mashle.app.domain.model.LengthUnit
import com.mashle.app.domain.model.MeasurementEntry
import com.mashle.app.domain.model.WeightEntry
import com.mashle.app.domain.model.WeightUnit
import com.mashle.app.domain.util.DateTimeUtils
import com.mashle.app.domain.util.MonthlyHeatmapData
import com.mashle.app.domain.util.UnitConverter
import com.mashle.app.domain.util.WeightContextTags
import com.mashle.app.ui.components.MashleCard
import com.mashle.app.ui.components.MashleFeedbackBanner
import com.mashle.app.ui.components.MashleIconBadge
import com.mashle.app.ui.components.MashlePrimaryButton
import com.mashle.app.ui.components.MashleSecondaryButton
import com.mashle.app.ui.theme.MashleNeonMint
import org.koin.compose.viewmodel.koinViewModel

/**
 * Tela de Histórico de registros de peso e medidas corporais com filtros,
 * animações de lista e ações rápidas de edição e exclusão.
 */
@Composable
fun HistoryScreen(
    onEditWeight: (Long) -> Unit,
    onEditMeasurement: (Long) -> Unit,
    onAddWeight: () -> Unit,
    onAddMeasurement: () -> Unit,
    viewModel: HistoryViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(18.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MashleIconBadge(icon = Icons.Filled.History, size = 44.dp)
            Column {
                Text(
                    text = "Histórico",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${state.items.size} registro(s) nesta visão",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Filtros: Todos / Peso / Medidas
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HistoryFilter.entries.forEach { filter ->
                val selected = state.selectedFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.onFilterSelected(filter) },
                    label = {
                        Text(
                            text = filter.labelPtBr,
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

        MashleFeedbackBanner(
            message = state.errorMessage,
            isError = true,
            modifier = Modifier.padding(top = 8.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.heatmap?.let { heatmap ->
                item(key = "consistency_heatmap") {
                    ConsistencyHeatmapCard(
                        heatmap = heatmap,
                        onPreviousMonth = viewModel::onPreviousMonth,
                        onNextMonth = viewModel::onNextMonth
                    )
                }
            }

            if (state.items.isEmpty()) {
                item(key = "empty_history") {
                    EmptyHistoryState(
                        filter = state.selectedFilter,
                        onAddWeight = onAddWeight,
                        onAddMeasurement = onAddMeasurement
                    )
                }
            } else {
                items(
                    items = state.items,
                    key = { it.uniqueKey }
                ) { item ->
                    when (item) {
                        is HistoryItem.Weight -> WeightHistoryCard(
                            entry = item.entry,
                            weightUnit = state.weightUnit,
                            onEditClick = { onEditWeight(item.entry.id) },
                            onDeleteClick = { viewModel.onRequestDelete(item) },
                            modifier = Modifier.animateItem()
                        )

                        is HistoryItem.Measurement -> MeasurementHistoryCard(
                            entry = item.entry,
                            lengthUnit = state.lengthUnit,
                            onEditClick = { onEditMeasurement(item.entry.id) },
                            onDeleteClick = { viewModel.onRequestDelete(item) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    // Diálogo de confirmação antes de excluir qualquer registro
    state.pendingDeleteItem?.let { item ->
        val description = when (item) {
            is HistoryItem.Weight -> {
                val formatted = UnitConverter.formatWeight(item.entry.weightKg, state.weightUnit)
                "o registro de peso ($formatted) de ${DateTimeUtils.formatDateTimeBr(item.recordedAtEpochMillis)}"
            }

            is HistoryItem.Measurement -> {
                "o registro de medidas de ${DateTimeUtils.formatDateTimeBr(item.recordedAtEpochMillis)}"
            }
        }

        AlertDialog(
            onDismissRequest = viewModel::onCancelDelete,
            title = { Text("Excluir registro?") },
            text = {
                Text("Tem certeza que deseja excluir $description? Esta ação não pode ser desfeita.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmDelete) {
                    Text(
                        text = "Excluir",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onCancelDelete) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ConsistencyHeatmapCard(
    heatmap: MonthlyHeatmapData,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val weekHeaders = listOf("D", "S", "T", "Q", "Q", "S", "S")
    val totalSlots = heatmap.leadingEmptySlots + heatmap.days.size
    val totalRows = (totalSlots + 6) / 7

    MashleCard(contentPadding = PaddingValues(16.dp)) {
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
                MashleIconBadge(icon = Icons.Filled.CalendarMonth)
                Column {
                    Text(
                        text = "Mapa de constância",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = heatmap.monthLabelPtBr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        imageVector = Icons.Filled.ChevronLeft,
                        contentDescription = "Mês anterior"
                    )
                }
                IconButton(
                    onClick = onNextMonth,
                    enabled = heatmap.canGoNextMonth
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Próximo mês"
                    )
                }
            }
        }

        // Cabeçalho dos dias da semana
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            weekHeaders.forEach { dayLetter ->
                Text(
                    text = dayLetter,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Grade do calendário (7 colunas)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until totalRows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (col in 0 until 7) {
                        val slot = row * 7 + col
                        val dayIndex = slot - heatmap.leadingEmptySlots
                        if (dayIndex !in heatmap.days.indices) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val cell = heatmap.days[dayIndex]
                            val cellColor = when {
                                cell.isFuture -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f)
                                cell.intensity == 0 -> MaterialTheme.colorScheme.surfaceContainerHigh
                                cell.intensity == 1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                cell.intensity == 2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                                else -> MashleNeonMint
                            }
                            val textColor = when {
                                cell.intensity >= 3 -> MaterialTheme.colorScheme.onPrimaryContainer
                                cell.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val borderMod = if (cell.isToday) {
                                Modifier.border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(8.dp)
                                )
                            } else {
                                Modifier
                            }

                            val dayHabitsSummary = buildList {
                                if (cell.hasWeight) add("peso")
                                if (cell.hasMeasurement) add("medidas")
                                if (cell.hasWorkout) add("treino")
                                if (cell.hasHydrationGoal) add("meta de água")
                            }
                            val cellDescription = buildString {
                                append("Dia ${cell.dayOfMonth}")
                                if (cell.isToday) append(", hoje")
                                if (dayHabitsSummary.isEmpty()) {
                                    append(": sem registros")
                                } else {
                                    append(": ${dayHabitsSummary.joinToString(", ")}")
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cellColor)
                                    .then(borderMod)
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = cellDescription
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cell.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (cell.isToday || cell.intensity > 0) FontWeight.Bold else FontWeight.Normal,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // Resumo de constância + legenda de intensidade
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${heatmap.activeDaysInMonth} dia(s) ativo(s) • ${heatmap.workoutsInMonth} treino(s) • Recorde: ${heatmap.longestHabitStreakDays}d",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.62f),
                    MashleNeonMint
                ).forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(swatch)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeightHistoryCard(
    entry: WeightEntry,
    weightUnit: WeightUnit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MashleCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MashleIconBadge(icon = Icons.Filled.MonitorWeight)
                Column {
                    Text(
                        text = UnitConverter.formatWeight(entry.weightKg, weightUnit),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = DateTimeUtils.formatDateTimeBr(entry.recordedAtEpochMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row {
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Editar peso",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Excluir peso",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        val parsedNote = WeightContextTags.parse(entry.note)
        if (parsedNote.tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                parsedNote.tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (parsedNote.freeText.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = parsedNote.freeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeasurementHistoryCard(
    entry: MeasurementEntry,
    lengthUnit: LengthUnit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MashleCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MashleIconBadge(
                    icon = Icons.Filled.Straighten,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Column {
                    Text(
                        text = "Medidas corporais",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = DateTimeUtils.formatDateTimeBr(entry.recordedAtEpochMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row {
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Editar medidas",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Excluir medidas",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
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
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    onClick = onEditClick
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryState(
    filter: HistoryFilter,
    onAddWeight: () -> Unit,
    onAddMeasurement: () -> Unit
) {
    val message = when (filter) {
        HistoryFilter.ALL -> "Você ainda não tem registros salvos. Que tal lançar seu primeiro peso ou medida?"
        HistoryFilter.WEIGHTS -> "Nenhum registro de peso encontrado ainda."
        HistoryFilter.MEASUREMENTS -> "Nenhum registro de medidas corporais encontrado ainda."
    }

    MashleCard(
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MashleIconBadge(icon = Icons.Filled.History, size = 56.dp)
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MashlePrimaryButton(
                    text = "Peso",
                    icon = Icons.Filled.Add,
                    onClick = onAddWeight,
                    height = 46.dp,
                    modifier = Modifier.weight(1f)
                )
                MashleSecondaryButton(
                    text = "Medidas",
                    icon = Icons.Filled.Straighten,
                    onClick = onAddMeasurement,
                    height = 46.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
